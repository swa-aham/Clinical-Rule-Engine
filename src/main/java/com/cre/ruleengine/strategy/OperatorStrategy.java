package com.cre.ruleengine.strategy;

/**
 * Strategy interface for operator evaluation.
 * Each implementation handles one comparison operator.
 */
public interface OperatorStrategy {

    /**
     * Evaluate whether the event field value satisfies the criteria.
     *
     * @param fieldValue      the value extracted from the patient event payload
     * @param criteriaValue   the primary comparison value stored in the criteria
     * @param criteriaValue2  the secondary value (used by BETWEEN)
     * @return true if condition is met
     */
    boolean evaluate(String fieldValue, String criteriaValue, String criteriaValue2);
}
