package com.cre.ruleengine.strategy;

import com.cre.entity.Criteria;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

/**
 * Registry that maps Criteria.Operator → OperatorStrategy.
 * Add new operators here without changing any other class.
 */
@Component
public class OperatorStrategyRegistry {

    private final Map<Criteria.Operator, OperatorStrategy> strategies = new EnumMap<>(Criteria.Operator.class);

    public OperatorStrategyRegistry() {
        strategies.put(Criteria.Operator.EQUALS,             new EqualsStrategy());
        strategies.put(Criteria.Operator.NOT_EQUALS,         new NotEqualsStrategy());
        strategies.put(Criteria.Operator.GREATER_THAN,       new GreaterThanStrategy());
        strategies.put(Criteria.Operator.LESS_THAN,          new LessThanStrategy());
        strategies.put(Criteria.Operator.GREATER_THAN_EQUAL, new GreaterThanEqualStrategy());
        strategies.put(Criteria.Operator.LESS_THAN_EQUAL,    new LessThanEqualStrategy());
        strategies.put(Criteria.Operator.BETWEEN,            new BetweenStrategy());
    }

    public OperatorStrategy get(Criteria.Operator operator) {
        OperatorStrategy strategy = strategies.get(operator);
        if (strategy == null) {
            throw new IllegalArgumentException("No strategy registered for operator: " + operator);
        }
        return strategy;
    }

    // ── Inner strategy implementations ───────────────────────────────────────

    private static class EqualsStrategy implements OperatorStrategy {
        @Override
        public boolean evaluate(String fieldValue, String criteriaValue, String criteriaValue2) {
            return fieldValue != null && fieldValue.equalsIgnoreCase(criteriaValue);
        }
    }

    private static class NotEqualsStrategy implements OperatorStrategy {
        @Override
        public boolean evaluate(String fieldValue, String criteriaValue, String criteriaValue2) {
            return fieldValue == null || !fieldValue.equalsIgnoreCase(criteriaValue);
        }
    }

    private static class GreaterThanStrategy implements OperatorStrategy {
        @Override
        public boolean evaluate(String fieldValue, String criteriaValue, String criteriaValue2) {
            return compareNumbers(fieldValue, criteriaValue) > 0;
        }
    }

    private static class LessThanStrategy implements OperatorStrategy {
        @Override
        public boolean evaluate(String fieldValue, String criteriaValue, String criteriaValue2) {
            return compareNumbers(fieldValue, criteriaValue) < 0;
        }
    }

    private static class GreaterThanEqualStrategy implements OperatorStrategy {
        @Override
        public boolean evaluate(String fieldValue, String criteriaValue, String criteriaValue2) {
            return compareNumbers(fieldValue, criteriaValue) >= 0;
        }
    }

    private static class LessThanEqualStrategy implements OperatorStrategy {
        @Override
        public boolean evaluate(String fieldValue, String criteriaValue, String criteriaValue2) {
            return compareNumbers(fieldValue, criteriaValue) <= 0;
        }
    }

    private static class BetweenStrategy implements OperatorStrategy {
        @Override
        public boolean evaluate(String fieldValue, String criteriaValue, String criteriaValue2) {
            if (criteriaValue2 == null) {
                throw new IllegalStateException("BETWEEN operator requires value2");
            }
            int cmpLow  = compareNumbers(fieldValue, criteriaValue);
            int cmpHigh = compareNumbers(fieldValue, criteriaValue2);
            return cmpLow >= 0 && cmpHigh <= 0;
        }
    }

    // ── Utility ──────────────────────────────────────────────────────────────

    private static int compareNumbers(String a, String b) {
        try {
            return new BigDecimal(a).compareTo(new BigDecimal(b));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Cannot compare non-numeric values: '" + a + "' vs '" + b + "'");
        }
    }
}
