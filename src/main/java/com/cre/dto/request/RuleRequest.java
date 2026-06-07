package com.cre.dto.request;

import com.cre.entity.Rule;
import com.cre.entity.RuleAction;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RuleRequest {

    @NotBlank(message = "Rule name is required")
    private String name;

    private String description;

    @NotNull(message = "Logic type is required (AND / OR)")
    private Rule.LogicType logicType;

    private String eventType;  // optional filter

    private Integer priority;

    @NotEmpty(message = "At least one criteria ID is required")
    private List<Long> criteriaIds;

    @NotEmpty(message = "At least one action is required")
    private List<ActionRequest> actions;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ActionRequest {
        @NotNull
        private RuleAction.ActionType actionType;
        @NotBlank
        private String actionValue;
    }
}
