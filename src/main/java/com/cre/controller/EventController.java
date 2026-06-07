package com.cre.controller;

import com.cre.dto.request.PatientEventRequest;
import com.cre.dto.response.ApiResponse;
import com.cre.dto.response.EventSubmitResponse;
import com.cre.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/events")
@RequiredArgsConstructor
@Tag(name = "Patient Events", description = "Simulate patient healthcare events")
public class EventController {

    private final EventService eventService;

    @PostMapping("/vitals")
    @Operation(summary = "Submit a vitals event (e.g. BP, age, BMI)",
               description = "Sample payload data: { \"age\": 45, \"systolicBP\": 150, \"diastolicBP\": 95 }")
    public ResponseEntity<ApiResponse<EventSubmitResponse>> submitVitals(
            @Valid @RequestBody PatientEventRequest req) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.ok("Vitals event published", eventService.submitVitals(req)));
    }

    @PostMapping("/labs")
    @Operation(summary = "Submit a lab result event (e.g. HbA1c, cholesterol)",
               description = "Sample payload data: { \"age\": 55, \"hba1c\": 10.2, \"glucose\": 240 }")
    public ResponseEntity<ApiResponse<EventSubmitResponse>> submitLabs(
            @Valid @RequestBody PatientEventRequest req) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.ok("Lab result event published", eventService.submitLabResult(req)));
    }

    @PostMapping("/medications")
    @Operation(summary = "Submit a medication event",
               description = "Sample payload data: { \"medicationName\": \"Metformin\", \"dosage\": \"500mg\", \"frequency\": \"BID\" }")
    public ResponseEntity<ApiResponse<EventSubmitResponse>> submitMedications(
            @Valid @RequestBody PatientEventRequest req) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.ok("Medication event published", eventService.submitMedication(req)));
    }

    @PostMapping("/encounters")
    @Operation(summary = "Submit an encounter event",
               description = "Sample payload data: { \"encounterType\": \"OUTPATIENT\", \"diagnosis\": \"Hypertension\", \"age\": 62 }")
    public ResponseEntity<ApiResponse<EventSubmitResponse>> submitEncounters(
            @Valid @RequestBody PatientEventRequest req) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.ok("Encounter event published", eventService.submitEncounter(req)));
    }
}
