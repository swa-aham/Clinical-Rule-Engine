package com.cre.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TriggeredActionResponse {
    private Long id;
    private String eventId;
    private String patientId;
    private Long ruleId;
    private String ruleName;
    private String actionType;
    private String actionValue;
    private LocalDateTime triggeredAt;
}
