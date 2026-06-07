package com.cre.ruleengine;

import com.cre.entity.Criteria;
import com.cre.ruleengine.strategy.OperatorStrategyRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("OperatorStrategyRegistry Tests")
class OperatorStrategyRegistryTest {

    private OperatorStrategyRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new OperatorStrategyRegistry();
    }

    @Nested
    @DisplayName("EQUALS operator")
    class Equals {
        @Test void matches_when_equal()        { assertThat(eval(Criteria.Operator.EQUALS, "Metformin", "Metformin", null)).isTrue(); }
        @Test void fails_when_not_equal()      { assertThat(eval(Criteria.Operator.EQUALS, "Lisinopril", "Metformin", null)).isFalse(); }
        @Test void case_insensitive()          { assertThat(eval(Criteria.Operator.EQUALS, "METFORMIN", "Metformin", null)).isTrue(); }
    }

    @Nested
    @DisplayName("NOT_EQUALS operator")
    class NotEquals {
        @Test void matches_when_different()    { assertThat(eval(Criteria.Operator.NOT_EQUALS, "Lisinopril", "Metformin", null)).isTrue(); }
        @Test void fails_when_same()           { assertThat(eval(Criteria.Operator.NOT_EQUALS, "Metformin", "Metformin", null)).isFalse(); }
    }

    @Nested
    @DisplayName("GREATER_THAN operator")
    class GreaterThan {
        @Test void matches_when_greater()      { assertThat(eval(Criteria.Operator.GREATER_THAN, "150", "140", null)).isTrue(); }
        @Test void fails_when_equal()          { assertThat(eval(Criteria.Operator.GREATER_THAN, "140", "140", null)).isFalse(); }
        @Test void fails_when_less()           { assertThat(eval(Criteria.Operator.GREATER_THAN, "130", "140", null)).isFalse(); }
        @Test void works_with_decimals()       { assertThat(eval(Criteria.Operator.GREATER_THAN, "9.1", "9", null)).isTrue(); }
    }

    @Nested
    @DisplayName("GREATER_THAN_EQUAL operator")
    class GreaterThanEqual {
        @Test void matches_when_greater()      { assertThat(eval(Criteria.Operator.GREATER_THAN_EQUAL, "150", "140", null)).isTrue(); }
        @Test void matches_when_equal()        { assertThat(eval(Criteria.Operator.GREATER_THAN_EQUAL, "140", "140", null)).isTrue(); }
        @Test void fails_when_less()           { assertThat(eval(Criteria.Operator.GREATER_THAN_EQUAL, "139", "140", null)).isFalse(); }
    }

    @Nested
    @DisplayName("LESS_THAN operator")
    class LessThan {
        @Test void matches_when_less()         { assertThat(eval(Criteria.Operator.LESS_THAN, "17", "18", null)).isTrue(); }
        @Test void fails_when_equal()          { assertThat(eval(Criteria.Operator.LESS_THAN, "18", "18", null)).isFalse(); }
        @Test void fails_when_greater()        { assertThat(eval(Criteria.Operator.LESS_THAN, "25", "18", null)).isFalse(); }
    }

    @Nested
    @DisplayName("LESS_THAN_EQUAL operator")
    class LessThanEqual {
        @Test void matches_when_equal()        { assertThat(eval(Criteria.Operator.LESS_THAN_EQUAL, "18", "18", null)).isTrue(); }
        @Test void matches_when_less()         { assertThat(eval(Criteria.Operator.LESS_THAN_EQUAL, "17", "18", null)).isTrue(); }
        @Test void fails_when_greater()        { assertThat(eval(Criteria.Operator.LESS_THAN_EQUAL, "19", "18", null)).isFalse(); }
    }

    @Nested
    @DisplayName("BETWEEN operator")
    class Between {
        @Test void matches_within_range()      { assertThat(eval(Criteria.Operator.BETWEEN, "45", "18", "75")).isTrue(); }
        @Test void matches_on_lower_bound()    { assertThat(eval(Criteria.Operator.BETWEEN, "18", "18", "75")).isTrue(); }
        @Test void matches_on_upper_bound()    { assertThat(eval(Criteria.Operator.BETWEEN, "75", "18", "75")).isTrue(); }
        @Test void fails_below_lower_bound()   { assertThat(eval(Criteria.Operator.BETWEEN, "17", "18", "75")).isFalse(); }
        @Test void fails_above_upper_bound()   { assertThat(eval(Criteria.Operator.BETWEEN, "76", "18", "75")).isFalse(); }

        @Test void throws_when_value2_missing() {
            assertThatThrownBy(() -> eval(Criteria.Operator.BETWEEN, "45", "18", null))
                    .isInstanceOf(IllegalStateException.class);
        }
    }

    @Test
    @DisplayName("Throws for unknown operator")
    void throws_for_null_operator() {
        assertThatThrownBy(() -> registry.get(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // Helper
    private boolean eval(Criteria.Operator op, String field, String v1, String v2) {
        return registry.get(op).evaluate(field, v1, v2);
    }
}
