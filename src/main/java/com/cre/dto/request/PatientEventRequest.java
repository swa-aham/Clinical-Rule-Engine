package com.cre.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.Map;

/**
 * Generic patient event payload — acts as base for all event types.
 * The 'data' map holds domain-specific fields (e.g. systolicBP, hba1c).
 */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PatientEventRequest {

    @NotBlank(message = "patientId is required")
    private String patientId;

    /** Additional free-form fields merged into the Kafka payload */
    @NotNull(message = "data is required")
    private Map<String, Object> data;
}
