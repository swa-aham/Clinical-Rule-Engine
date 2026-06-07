package com.cre.service;

import com.cre.dto.request.RuleRequest;
import com.cre.dto.response.RuleResponse;
import com.cre.entity.Criteria;
import com.cre.entity.Rule;
import com.cre.entity.RuleAction;
import com.cre.exception.DuplicateResourceException;
import com.cre.exception.ResourceNotFoundException;
import com.cre.repository.RuleRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RuleService Tests")
class RuleServiceTest {

    @Mock
    private RuleRepository ruleRepository;

    @Mock
    private CriteriaService criteriaService;

    @InjectMocks
    private RuleService ruleService;

    @Test
    @DisplayName("Create rule successfully")
    void create_rule_success() {
        Criteria criteria = Criteria.builder()
                .id(1L).name("Age 18-75").fieldName("age")
                .operator(Criteria.Operator.BETWEEN)
                .dataType(Criteria.DataType.NUMBER)
                .value("18").value2("75").build();

        when(ruleRepository.existsByName(anyString())).thenReturn(false);
        when(criteriaService.findById(1L)).thenReturn(criteria);
        when(ruleRepository.save(any())).thenAnswer(inv -> {
            Rule r = inv.getArgument(0);
            r.setId(10L);
            return r;
        });

        RuleRequest req = RuleRequest.builder()
                .name("Hypertension CPT Rule")
                .logicType(Rule.LogicType.AND)
                .eventType("VITALS")
                .criteriaIds(List.of(1L))
                .actions(List.of(new RuleRequest.ActionRequest(
                        RuleAction.ActionType.ADD_CPT_CODE, "3077F")))
                .build();

        RuleResponse resp = ruleService.create(req);

        assertThat(resp.getId()).isEqualTo(10L);
        assertThat(resp.getName()).isEqualTo("Hypertension CPT Rule");
        assertThat(resp.getIsActive()).isFalse();
        assertThat(resp.getCriteria()).hasSize(1);
        assertThat(resp.getActions()).hasSize(1);
        assertThat(resp.getActions().get(0).getActionValue()).isEqualTo("3077F");
    }

    @Test
    @DisplayName("Create rule throws on duplicate name")
    void create_rule_duplicate_throws() {
        when(ruleRepository.existsByName(anyString())).thenReturn(true);

        RuleRequest req = RuleRequest.builder()
                .name("Existing Rule").logicType(Rule.LogicType.AND)
                .criteriaIds(List.of(1L))
                .actions(List.of(new RuleRequest.ActionRequest(
                        RuleAction.ActionType.CREATE_ALERT, "Alert!")))
                .build();

        assertThatThrownBy(() -> ruleService.create(req))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    @DisplayName("Activate rule sets isActive to true")
    void activate_rule() {
        Rule rule = Rule.builder().id(1L).name("My Rule").isActive(false)
                .logicType(Rule.LogicType.AND).build();
        when(ruleRepository.findById(1L)).thenReturn(Optional.of(rule));
        when(ruleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RuleResponse resp = ruleService.activate(1L);
        assertThat(resp.getIsActive()).isTrue();
    }

    @Test
    @DisplayName("Deactivate rule sets isActive to false")
    void deactivate_rule() {
        Rule rule = Rule.builder().id(1L).name("My Rule").isActive(true)
                .logicType(Rule.LogicType.AND).build();
        when(ruleRepository.findById(1L)).thenReturn(Optional.of(rule));
        when(ruleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RuleResponse resp = ruleService.deactivate(1L);
        assertThat(resp.getIsActive()).isFalse();
    }

    @Test
    @DisplayName("Activate throws ResourceNotFoundException for missing rule")
    void activate_throws_when_rule_missing() {
        when(ruleRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> ruleService.activate(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
