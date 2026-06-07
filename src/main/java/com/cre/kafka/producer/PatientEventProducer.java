package com.cre.kafka.producer;

import com.cre.dto.PatientEventMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Publishes patient events to the patient-events Kafka topic.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PatientEventProducer {

    private final KafkaTemplate<String, PatientEventMessage> kafkaTemplate;

    @Value("${kafka.topics.patient-events}")
    private String patientEventsTopic;

    /**
     * Publish an event. Uses patientId as the message key so all events for
     * one patient land in the same partition (preserving order per patient).
     */
    public void publish(PatientEventMessage event) {
        log.info("Publishing event to Kafka: eventId={} patientId={} type={}",
                event.getEventId(), event.getPatientId(), event.getEventType());

        CompletableFuture<SendResult<String, PatientEventMessage>> future =
                kafkaTemplate.send(patientEventsTopic, event.getPatientId(), event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish event eventId={}: {}", event.getEventId(), ex.getMessage(), ex);
            } else {
                log.debug("Event published: eventId={} offset={}",
                        event.getEventId(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}
