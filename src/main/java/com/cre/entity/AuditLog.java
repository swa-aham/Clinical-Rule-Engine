package com.cre.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 100)
    private String eventId;

    @Column(name = "patient_id", nullable = false, length = 100)
    private String patientId;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "rules_evaluated", nullable = false)
    @Builder.Default
    private Integer rulesEvaluated = 0;

    @Column(name = "rules_matched", nullable = false)
    @Builder.Default
    private Integer rulesMatched = 0;

    @Column(name = "matched_rules")
    private String matchedRules;   // comma-separated rule names

    @Column(name = "actions_fired", nullable = false)
    @Builder.Default
    private Integer actionsFired = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private Status status = Status.PROCESSED;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "processed_at", nullable = false)
    @Builder.Default
    private LocalDateTime processedAt = LocalDateTime.now();

    public enum Status {
        PROCESSED, FAILED, SKIPPED
    }
}
