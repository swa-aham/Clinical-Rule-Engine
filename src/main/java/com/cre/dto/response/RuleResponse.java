package com.cre.dto.response;

import com.cre.entity.Rule;
import com.cre.entity.RuleAction;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RuleResponse {
    private Long id;
    private String name;
    private String description;
    private Rule.LogicType logicType;
    private Boolean isActive;
    private Integer priority;
    private String eventType;
    private List<CriteriaResponse> criteria;
    private List<ActionResponse> actions;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ActionResponse {
        private Long id;
        private RuleAction.ActionType actionType;
        private String actionValue;
        private Integer displayOrder;
    }
}
