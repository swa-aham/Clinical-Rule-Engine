package com.cre.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "rule_actions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RuleAction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rule_id", nullable = false)
    private Rule rule;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false, length = 50)
    private ActionType actionType;

    @Column(name = "action_value", nullable = false, length = 200)
    private String actionValue;

    @Column(name = "display_order", nullable = false)
    @Builder.Default
    private Integer displayOrder = 0;

    public enum ActionType {
        ADD_ICD_CODE,
        ADD_CPT_CODE,
        CREATE_ALERT,
        CREATE_REFERRAL
    }
}
