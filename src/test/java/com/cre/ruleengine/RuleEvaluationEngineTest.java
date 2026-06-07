package com.cre.ruleengine;

import com.cre.dto.PatientEventMessage;
import com.cre.entity.*;
import com.cre.repository.RuleRepository;
import com.cre.ruleengine.engine.RuleEvaluationEngine;
import com.cre.ruleengine.strategy.OperatorStrategyRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("RuleEvaluationEngine Tests")
class RuleEvaluationEngineTest {

    @Mock
    private RuleRepository ruleRepository;

    private RuleEvaluationEngine engine;

    @BeforeEach
    void setUp() {
        engine = new RuleEvaluationEngine(ruleRepository, new OperatorStrategyRegistry());
    }

    @Test
    @DisplayName("AND rule matches when all conditions satisfied")
    void and_rule_matches_when_all_conditions_met() {
        Rule rule = buildHypertensionRule(Rule.LogicType.AND);
        when(ruleRepository.findActiveRulesForEventType(anyString())).thenReturn(List.of(rule));

        PatientEventMessage event = buildEvent(Map.of("age", "45", "systolicBP", "150"));
        List<Rule> matched = engine.evaluate(event);

        assertThat(matched).hasSize(1);
        assertThat(matched.get(0).getName()).isEqualTo("Test Hypertension Rule");
    }

    @Test
    @DisplayName("AND rule does NOT match when one condition fails")
    void and_rule_fails_when_one_condition_not_met() {
        Rule rule = buildHypertensionRule(Rule.LogicType.AND);
        when(ruleRepository.findActiveRulesForEventType(anyString())).thenReturn(List.of(rule));

        // systolicBP = 120 → GREATER_THAN_EQUAL 140 → false
        PatientEventMessage event = buildEvent(Map.of("age", "45", "systolicBP", "120"));
        List<Rule> matched = engine.evaluate(event);

        assertThat(matched).isEmpty();
    }

    @Test
    @DisplayName("OR rule matches when at least one condition satisfied")
    void or_rule_matches_when_one_condition_met() {
        Rule rule = buildHypertensionRule(Rule.LogicType.OR);
        when(ruleRepository.findActiveRulesForEventType(anyString())).thenReturn(List.of(rule));

        // age is 10 (out of 18-75 BETWEEN range) but systolicBP = 160 (>= 140 → true)
        PatientEventMessage event = buildEvent(Map.of("age", "10", "systolicBP", "160"));
        List<Rule> matched = engine.evaluate(event);

        assertThat(matched).hasSize(1);
    }

    @Test
    @DisplayName("Missing field in payload causes condition to fail")
    void missing_field_causes_condition_to_fail() {
        Rule rule = buildHypertensionRule(Rule.LogicType.AND);
        when(ruleRepository.findActiveRulesForEventType(anyString())).thenReturn(List.of(rule));

        // No systolicBP in payload
        PatientEventMessage event = buildEvent(Map.of("age", "45"));
        List<Rule> matched = engine.evaluate(event);

        assertThat(matched).isEmpty();
    }

    @Test
    @DisplayName("Returns empty list when no active rules")
    void returns_empty_when_no_rules() {
        when(ruleRepository.findActiveRulesForEventType(anyString())).thenReturn(List.of());
        List<Rule> matched = engine.evaluate(buildEvent(Map.of("age", "45", "systolicBP", "160")));
        assertThat(matched).isEmpty();
    }

    // ── Builders ──────────────────────────────────────────────────────────────

    private Rule buildHypertensionRule(Rule.LogicType logicType) {
        Criteria ageCriteria = Criteria.builder()
                .id(1L).name("Age 18-75").fieldName("age")
                .operator(Criteria.Operator.BETWEEN).dataType(Criteria.DataType.NUMBER)
                .value("18").value2("75").build();

        Criteria bpCriteria = Criteria.builder()
                .id(2L).name("SystolicBP >= 140").fieldName("systolicBP")
                .operator(Criteria.Operator.GREATER_THAN_EQUAL).dataType(Criteria.DataType.NUMBER)
                .value("140").build();

        Rule rule = Rule.builder()
                .id(1L).name("Test Hypertension Rule").isActive(true)
                .logicType(logicType).priority(10).eventType("VITALS")
                .build();

        RuleCondition c1 = RuleCondition.builder().rule(rule).criteria(ageCriteria).displayOrder(0).build();
        RuleCondition c2 = RuleCondition.builder().rule(rule).criteria(bpCriteria).displayOrder(1).build();
        rule.getConditions().add(c1);
        rule.getConditions().add(c2);

        RuleAction action = RuleAction.builder()
                .rule(rule).actionType(RuleAction.ActionType.ADD_CPT_CODE)
                .actionValue("3077F").displayOrder(0).build();
        rule.getActions().add(action);

        return rule;
    }

    private PatientEventMessage buildEvent(Map<String, Object> payload) {
        return PatientEventMessage.builder()
                .eventId(UUID.randomUUID().toString())
                .patientId("P001")
                .eventType("VITALS")
                .payload(payload)
                .timestamp(LocalDateTime.now())
                .build();
    }
}
