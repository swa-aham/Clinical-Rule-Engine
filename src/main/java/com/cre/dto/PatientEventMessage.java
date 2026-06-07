package com.cre.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * The canonical event message serialized to/from Kafka.
 */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class PatientEventMessage {

    private String eventId;
    private String patientId;
    private String eventType;    // VITALS, LAB_RESULT, MEDICATION, ENCOUNTER
    private Map<String, Object> payload;
    private LocalDateTime timestamp;
}
