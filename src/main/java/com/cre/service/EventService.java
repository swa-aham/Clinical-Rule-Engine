package com.cre.service;

import com.cre.dto.PatientEventMessage;
import com.cre.dto.request.PatientEventRequest;
import com.cre.dto.response.EventSubmitResponse;
import com.cre.kafka.producer.PatientEventProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventService {

    private final PatientEventProducer producer;

    public EventSubmitResponse submitVitals(PatientEventRequest req) {
        return submit("VITALS", req);
    }

    public EventSubmitResponse submitLabResult(PatientEventRequest req) {
        return submit("LAB_RESULT", req);
    }

    public EventSubmitResponse submitMedication(PatientEventRequest req) {
        return submit("MEDICATION", req);
    }

    public EventSubmitResponse submitEncounter(PatientEventRequest req) {
        return submit("ENCOUNTER", req);
    }

    private EventSubmitResponse submit(String eventType, PatientEventRequest req) {
        String eventId = UUID.randomUUID().toString();

        // Merge patientId into payload so rule engine can access it if needed
        Map<String, Object> payload = new HashMap<>(req.getData());
        payload.put("patientId", req.getPatientId());

        PatientEventMessage message = PatientEventMessage.builder()
                .eventId(eventId)
                .patientId(req.getPatientId())
                .eventType(eventType)
                .payload(payload)
                .timestamp(LocalDateTime.now())
                .build();

        producer.publish(message);
        log.info("Submitted {} event: id={} patient={}", eventType, eventId, req.getPatientId());

        return EventSubmitResponse.builder()
                .eventId(eventId)
                .patientId(req.getPatientId())
                .eventType(eventType)
                .status("PUBLISHED")
                .message("Event published to Kafka successfully")
                .build();
    }
}
