package com.cre.ruleengine.engine;

import com.cre.dto.PatientEventMessage;
import com.cre.entity.*;
import com.cre.repository.RuleRepository;
import com.cre.ruleengine.strategy.OperatorStrategyRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Core rule evaluation engine.
 *
 * Design decisions:
 * - Metadata-driven: no hardcoded business logic here.
 * - Strategy pattern: operator evaluation is delegated to OperatorStrategyRegistry.
 * - Stateless: loads rules from DB on each invocation (cache can be added later).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RuleEvaluationEngine {

    private final RuleRepository ruleRepository;
    private final OperatorStrategyRegistry strategyRegistry;

    /**
     * Evaluate all active rules against the incoming event.
     *
     * @param event the patient event message from Kafka
     * @return list of rules that matched
     */
    public List<Rule> evaluate(PatientEventMessage event) {
        List<Rule> activeRules = ruleRepository.findActiveRulesForEventType(event.getEventType());
        log.debug("Evaluating {} active rules for eventType={}", activeRules.size(), event.getEventType());

        List<Rule> matchedRules = new ArrayList<>();

        for (Rule rule : activeRules) {
            try {
                if (evaluateRule(rule, event.getPayload())) {
                    log.info("Rule MATCHED: '{}' for patient={}", rule.getName(), event.getPatientId());
                    matchedRules.add(rule);
                }
            } catch (Exception ex) {
                log.warn("Error evaluating rule '{}': {}", rule.getName(), ex.getMessage());
            }
        }

        return matchedRules;
    }

    /**
     * Evaluate a single rule against a payload map.
     *
     * The rule's logicType (AND/OR) determines how criteria results are combined.
     */
    private boolean evaluateRule(Rule rule, Map<String, Object> payload) {
        List<RuleCondition> conditions = rule.getConditions();
        if (conditions.isEmpty()) {
            log.warn("Rule '{}' has no conditions — skipping", rule.getName());
            return false;
        }

        if (rule.getLogicType() == Rule.LogicType.AND) {
            return conditions.stream().allMatch(c -> evaluateCriteria(c.getCriteria(), payload));
        } else {
            return conditions.stream().anyMatch(c -> evaluateCriteria(c.getCriteria(), payload));
        }
    }

    /**
     * Evaluate a single criterion against a field in the payload.
     */
    private boolean evaluateCriteria(Criteria criteria, Map<String, Object> payload) {
        Object rawValue = payload.get(criteria.getFieldName());
        if (rawValue == null) {
            log.debug("Field '{}' not found in payload — criteria '{}' fails",
                    criteria.getFieldName(), criteria.getName());
            return false;
        }

        String fieldValue = rawValue.toString();
        log.debug("Criteria='{}' field='{}' value='{}' op={} criteriaVal='{}'",
                criteria.getName(), criteria.getFieldName(), fieldValue,
                criteria.getOperator(), criteria.getValue());

        return strategyRegistry
                .get(criteria.getOperator())
                .evaluate(fieldValue, criteria.getValue(), criteria.getValue2());
    }
}
