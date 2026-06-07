package com.cre.dto.response;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EventSubmitResponse {
    private String eventId;
    private String patientId;
    private String eventType;
    private String status;
    private String message;
}
