package com.cre.service;

import com.cre.dto.PatientEventMessage;
import com.cre.dto.request.PatientEventRequest;
import com.cre.dto.response.EventSubmitResponse;
import com.cre.kafka.producer.PatientEventProducer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("EventService Tests")
class EventServiceTest {

    @Mock
    private PatientEventProducer producer;

    @InjectMocks
    private EventService eventService;

    @Test
    @DisplayName("submitVitals publishes VITALS event with correct fields")
    void submit_vitals_publishes_correct_event() {
        PatientEventRequest req = PatientEventRequest.builder()
                .patientId("P123")
                .data(Map.of("age", 45, "systolicBP", 155))
                .build();

        EventSubmitResponse resp = eventService.submitVitals(req);

        assertThat(resp.getPatientId()).isEqualTo("P123");
        assertThat(resp.getEventType()).isEqualTo("VITALS");
        assertThat(resp.getStatus()).isEqualTo("PUBLISHED");
        assertThat(resp.getEventId()).isNotBlank();

        ArgumentCaptor<PatientEventMessage> captor = ArgumentCaptor.forClass(PatientEventMessage.class);
        verify(producer).publish(captor.capture());

        PatientEventMessage msg = captor.getValue();
        assertThat(msg.getEventType()).isEqualTo("VITALS");
        assertThat(msg.getPatientId()).isEqualTo("P123");
        assertThat(msg.getPayload()).containsKey("systolicBP");
        assertThat(msg.getPayload()).containsEntry("patientId", "P123");
    }

    @Test
    @DisplayName("submitLabResult publishes LAB_RESULT event")
    void submit_lab_result_publishes_correct_event_type() {
        PatientEventRequest req = PatientEventRequest.builder()
                .patientId("P456")
                .data(Map.of("hba1c", 10.5))
                .build();

        EventSubmitResponse resp = eventService.submitLabResult(req);
        assertThat(resp.getEventType()).isEqualTo("LAB_RESULT");
        verify(producer).publish(argThat(m -> "LAB_RESULT".equals(m.getEventType())));
    }

    @Test
    @DisplayName("submitMedication publishes MEDICATION event")
    void submit_medication_publishes_correct_event_type() {
        PatientEventRequest req = PatientEventRequest.builder()
                .patientId("P789")
                .data(Map.of("medicationName", "Metformin"))
                .build();

        EventSubmitResponse resp = eventService.submitMedication(req);
        assertThat(resp.getEventType()).isEqualTo("MEDICATION");
        verify(producer).publish(argThat(m -> "MEDICATION".equals(m.getEventType())));
    }

    @Test
    @DisplayName("submitEncounter publishes ENCOUNTER event")
    void submit_encounter_publishes_correct_event_type() {
        PatientEventRequest req = PatientEventRequest.builder()
                .patientId("P999")
                .data(Map.of("encounterType", "OUTPATIENT"))
                .build();

        EventSubmitResponse resp = eventService.submitEncounter(req);
        assertThat(resp.getEventType()).isEqualTo("ENCOUNTER");
        verify(producer).publish(argThat(m -> "ENCOUNTER".equals(m.getEventType())));
    }

    @Test
    @DisplayName("Each event gets a unique eventId")
    void each_event_gets_unique_id() {
        PatientEventRequest req = PatientEventRequest.builder()
                .patientId("P001").data(Map.of("age", 30)).build();

        String id1 = eventService.submitVitals(req).getEventId();
        String id2 = eventService.submitVitals(req).getEventId();

        assertThat(id1).isNotEqualTo(id2);
    }
}
