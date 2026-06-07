package com.cre.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "triggered_actions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TriggeredAction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 100)
    private String eventId;

    @Column(name = "patient_id", nullable = false, length = 100)
    private String patientId;

    @Column(name = "rule_id", nullable = false)
    private Long ruleId;

    @Column(name = "rule_name", nullable = false, length = 150)
    private String ruleName;

    @Column(name = "action_type", nullable = false, length = 50)
    private String actionType;

    @Column(name = "action_value", nullable = false, length = 200)
    private String actionValue;

    @Column(name = "triggered_at", nullable = false)
    @Builder.Default
    private LocalDateTime triggeredAt = LocalDateTime.now();
}
