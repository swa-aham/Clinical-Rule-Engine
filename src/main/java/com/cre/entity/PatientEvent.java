package com.cre.entity;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Stores a copy of every inbound Kafka event.
 *
 * Payload is stored as JSON text via a JPA AttributeConverter so that
 * the entity works transparently with both PostgreSQL (JSONB column)
 * and H2 (VARCHAR column used in tests).
 */
@Entity
@Table(name = "patient_events")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PatientEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 100)
    private String eventId;

    @Column(name = "patient_id", nullable = false, length = 100)
    private String patientId;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Convert(converter = PatientEvent.PayloadConverter.class)
    @Column(columnDefinition = "text", nullable = false)
    private Map<String, Object> payload;

    @Column(name = "received_at", nullable = false)
    @Builder.Default
    private LocalDateTime receivedAt = LocalDateTime.now();

    @Converter
    public static class PayloadConverter
            implements AttributeConverter<Map<String, Object>, String> {

        private static final ObjectMapper MAPPER = new ObjectMapper();

        @Override
        public String convertToDatabaseColumn(Map<String, Object> attribute) {
            if (attribute == null) return null;
            try {
                return MAPPER.writeValueAsString(attribute);
            } catch (JsonProcessingException e) {
                throw new IllegalArgumentException("Could not serialize payload", e);
            }
        }

        @Override
        public Map<String, Object> convertToEntityAttribute(String dbData) {
            if (dbData == null) return new HashMap<>();
            try {
                return MAPPER.readValue(dbData, new TypeReference<>() {});
            } catch (JsonProcessingException e) {
                throw new IllegalArgumentException("Could not deserialize payload", e);
            }
        }
    }
}
