package com.cre.dto.response;

import com.cre.entity.AuditLog;
import lombok.*;

import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLogResponse {
    private Long id;
    private String eventId;
    private String patientId;
    private String eventType;
    private Integer rulesEvaluated;
    private Integer rulesMatched;
    private String matchedRules;
    private Integer actionsFired;
    private AuditLog.Status status;
    private String errorMessage;
    private LocalDateTime processedAt;
}
