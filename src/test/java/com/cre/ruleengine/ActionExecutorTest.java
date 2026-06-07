package com.cre.ruleengine;

import com.cre.dto.PatientEventMessage;
import com.cre.entity.*;
import com.cre.repository.TriggeredActionRepository;
import com.cre.ruleengine.engine.ActionExecutor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ActionExecutor Tests")
class ActionExecutorTest {

    @Mock
    private TriggeredActionRepository triggeredActionRepository;

    @InjectMocks
    private ActionExecutor actionExecutor;

    @Test
    @DisplayName("Executes all actions of a matched rule and saves them")
    void executes_and_persists_all_actions() {
        Rule rule = buildRule();
        PatientEventMessage event = PatientEventMessage.builder()
                .eventId(UUID.randomUUID().toString())
                .patientId("P001").eventType("VITALS")
                .payload(Map.of("systolicBP", "160"))
                .timestamp(LocalDateTime.now()).build();

        when(triggeredActionRepository.save(any())).thenAnswer(inv -> {
            TriggeredAction ta = inv.getArgument(0);
            ta.setId(1L);
            return ta;
        });

        List<TriggeredAction> fired = actionExecutor.execute(event, rule);

        assertThat(fired).hasSize(2);
        verify(triggeredActionRepository, times(2)).save(any(TriggeredAction.class));

        ArgumentCaptor<TriggeredAction> captor = ArgumentCaptor.forClass(TriggeredAction.class);
        verify(triggeredActionRepository, times(2)).save(captor.capture());

        List<TriggeredAction> saved = captor.getAllValues();
        assertThat(saved).extracting(TriggeredAction::getActionType)
                .containsExactlyInAnyOrder("ADD_CPT_CODE", "CREATE_ALERT");
        assertThat(saved).extracting(TriggeredAction::getPatientId)
                .containsOnly("P001");
        assertThat(saved).extracting(TriggeredAction::getRuleId)
                .containsOnly(rule.getId());
    }

    private Rule buildRule() {
        Rule rule = Rule.builder()
                .id(1L).name("Hypertension CPT Rule").isActive(true)
                .logicType(Rule.LogicType.AND).build();

        RuleAction a1 = RuleAction.builder()
                .id(1L).rule(rule)
                .actionType(RuleAction.ActionType.ADD_CPT_CODE)
                .actionValue("3077F").displayOrder(0).build();

        RuleAction a2 = RuleAction.builder()
                .id(2L).rule(rule)
                .actionType(RuleAction.ActionType.CREATE_ALERT)
                .actionValue("Hypertension detected").displayOrder(1).build();

        rule.getActions().add(a1);
        rule.getActions().add(a2);
        return rule;
    }
}
