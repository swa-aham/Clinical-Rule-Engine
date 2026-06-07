package com.cre.kafka;

import com.cre.dto.PatientEventMessage;
import com.cre.entity.*;
import com.cre.kafka.producer.PatientEventProducer;
import com.cre.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Full integration test: REST → Kafka → Consumer → Rule Engine → DB
 * Uses embedded Kafka and H2 (no Docker needed).
 */
@SpringBootTest
@ActiveProfiles("test")
@EmbeddedKafka(
    partitions = 1,
    topics = {"patient-events", "audit-events", "patient-events.DLT"},
    brokerProperties = {
        "listeners=PLAINTEXT://localhost:9093",
        "port=9093"
    }
)
@TestPropertySource(properties = {
    "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
    "kafka.topics.patient-events=patient-events",
    "spring.kafka.consumer.auto-offset-reset=earliest"
})
@DirtiesContext
@DisplayName("Kafka Integration Tests")
class PatientEventIntegrationTest {

    @Autowired
    private PatientEventProducer producer;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private TriggeredActionRepository triggeredActionRepository;

    @Autowired
    private PatientEventRepository patientEventRepository;

    @Autowired
    private RuleRepository ruleRepository;

    @Autowired
    private CriteriaRepository criteriaRepository;

    @BeforeEach
    void setUp() {
        // Clean slate before each test
        triggeredActionRepository.deleteAll();
        auditLogRepository.deleteAll();
        patientEventRepository.deleteAll();
    }

    @Test
    @DisplayName("Vitals event matching hypertension rule triggers CPT code action")
    void vitals_event_triggers_hypertension_rule() throws Exception {
        // The sample data from schema.sql is loaded; find the active rule
        List<Rule> activeRules = ruleRepository.findByIsActiveTrue();
        assertThat(activeRules).isNotEmpty();

        String patientId = "IT-PATIENT-" + UUID.randomUUID().toString().substring(0, 8);
        String eventId   = UUID.randomUUID().toString();

        PatientEventMessage msg = PatientEventMessage.builder()
                .eventId(eventId)
                .patientId(patientId)
                .eventType("VITALS")
                .payload(Map.of("age", "45", "systolicBP", "155"))
                .timestamp(LocalDateTime.now())
                .build();

        producer.publish(msg);

        // Wait up to 10s for the consumer to process the event
        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            List<AuditLog> logs = auditLogRepository.findByPatientIdOrderByProcessedAtDesc(patientId);
            assertThat(logs).isNotEmpty();
            AuditLog log = logs.get(0);
            assertThat(log.getEventId()).isEqualTo(eventId);
            assertThat(log.getStatus()).isEqualTo(AuditLog.Status.PROCESSED);
            assertThat(log.getRulesMatched()).isGreaterThanOrEqualTo(1);
            assertThat(log.getActionsFired()).isGreaterThanOrEqualTo(1);
        });

        // Verify triggered actions were persisted
        List<TriggeredAction> actions = triggeredActionRepository.findByEventId(eventId);
        assertThat(actions).isNotEmpty();
        assertThat(actions).anyMatch(a -> "ADD_CPT_CODE".equals(a.getActionType())
                && "3077F".equals(a.getActionValue()));
    }

    @Test
    @DisplayName("Event that does NOT match any rule still generates an audit log with 0 matches")
    void non_matching_event_generates_audit_log() {
        String patientId = "IT-NOMATCH-" + UUID.randomUUID().toString().substring(0, 8);
        String eventId   = UUID.randomUUID().toString();

        // age = 80 → outside 18-75 BETWEEN range → should not match hypertension rule
        PatientEventMessage msg = PatientEventMessage.builder()
                .eventId(eventId)
                .patientId(patientId)
                .eventType("VITALS")
                .payload(Map.of("age", "80", "systolicBP", "160"))
                .timestamp(LocalDateTime.now())
                .build();

        producer.publish(msg);

        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            List<AuditLog> logs = auditLogRepository.findByPatientIdOrderByProcessedAtDesc(patientId);
            assertThat(logs).isNotEmpty();
            AuditLog log = logs.get(0);
            assertThat(log.getStatus()).isEqualTo(AuditLog.Status.PROCESSED);
            assertThat(log.getRulesMatched()).isEqualTo(0);
            assertThat(log.getActionsFired()).isEqualTo(0);
        });

        List<TriggeredAction> actions = triggeredActionRepository.findByEventId(eventId);
        assertThat(actions).isEmpty();
    }

    @Test
    @DisplayName("Lab result event triggers HbA1c alert rule")
    void lab_event_triggers_hba1c_alert_rule() {
        String patientId = "IT-LAB-" + UUID.randomUUID().toString().substring(0, 8);
        String eventId   = UUID.randomUUID().toString();

        PatientEventMessage msg = PatientEventMessage.builder()
                .eventId(eventId)
                .patientId(patientId)
                .eventType("LAB_RESULT")
                .payload(Map.of("age", "52", "hba1c", "10.5"))
                .timestamp(LocalDateTime.now())
                .build();

        producer.publish(msg);

        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            List<TriggeredAction> actions = triggeredActionRepository.findByEventId(eventId);
            assertThat(actions).isNotEmpty();
            assertThat(actions).anyMatch(a -> "CREATE_ALERT".equals(a.getActionType()));
            assertThat(actions).anyMatch(a -> "ADD_ICD_CODE".equals(a.getActionType())
                    && "E11.65".equals(a.getActionValue()));
        });
    }

    @Test
    @DisplayName("Duplicate event ID is not processed twice")
    void duplicate_event_not_processed_twice() throws InterruptedException {
        String patientId = "IT-DUP-" + UUID.randomUUID().toString().substring(0, 8);
        String eventId   = UUID.randomUUID().toString();

        PatientEventMessage msg = PatientEventMessage.builder()
                .eventId(eventId)
                .patientId(patientId)
                .eventType("VITALS")
                .payload(Map.of("age", "45", "systolicBP", "155"))
                .timestamp(LocalDateTime.now())
                .build();

        producer.publish(msg);
        // Publish same eventId again
        producer.publish(msg);

        // Wait for both to be consumed
        TimeUnit.SECONDS.sleep(5);

        // Only one PatientEvent record should exist for this eventId
        long count = patientEventRepository.findAll().stream()
                .filter(e -> e.getEventId().equals(eventId))
                .count();
        assertThat(count).isEqualTo(1);
    }
}
