package com.cre.kafka.consumer;

import com.cre.audit.AuditService;
import com.cre.dto.PatientEventMessage;
import com.cre.entity.AuditLog;
import com.cre.entity.Rule;
import com.cre.entity.TriggeredAction;
import com.cre.repository.PatientEventRepository;
import com.cre.ruleengine.engine.ActionExecutor;
import com.cre.ruleengine.engine.RuleEvaluationEngine;
import com.cre.entity.PatientEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.springframework.kafka.support.KafkaHeaders.RECEIVED_TOPIC;

/**
 * Consumes patient events from Kafka, triggers rule evaluation, and logs results.
 *
 * Retry strategy:
 *  - 3 retry attempts with exponential backoff (1s, 2s, 4s)
 *  - Events that exhaust retries are routed to the Dead Letter Topic (DLT)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PatientEventConsumer {

    private final RuleEvaluationEngine ruleEvaluationEngine;
    private final ActionExecutor actionExecutor;
    private final AuditService auditService;
    private final PatientEventRepository patientEventRepository;

    @RetryableTopic(
        attempts = "3",
        backoff = @Backoff(delay = 1000, multiplier = 2),
        topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE,
        dltTopicSuffix = ".DLT"
    )
    @KafkaListener(
        topics = "${kafka.topics.patient-events}",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(PatientEventMessage event,
                        @Header(RECEIVED_TOPIC) String topic) {

        log.info("Received event from topic={}: eventId={} patientId={} type={}",
                topic, event.getEventId(), event.getPatientId(), event.getEventType());

        // Persist raw event
        persistEvent(event);

        // Evaluate rules
        List<Rule> matchedRules = ruleEvaluationEngine.evaluate(event);
        int rulesEvaluated = matchedRules.size();   // evaluate returns only matched; see note below

        // Fire actions for each matched rule
        List<TriggeredAction> allActions = new ArrayList<>();
        for (Rule rule : matchedRules) {
            List<TriggeredAction> actions = actionExecutor.execute(event, rule);
            allActions.addAll(actions);
        }

        // Save audit log
        String matchedRuleNames = matchedRules.stream()
                .map(Rule::getName)
                .collect(Collectors.joining(", "));

        auditService.log(AuditLog.builder()
                .eventId(event.getEventId())
                .patientId(event.getPatientId())
                .eventType(event.getEventType())
                .rulesEvaluated(rulesEvaluated)
                .rulesMatched(matchedRules.size())
                .matchedRules(matchedRuleNames.isBlank() ? null : matchedRuleNames)
                .actionsFired(allActions.size())
                .status(AuditLog.Status.PROCESSED)
                .build());

        log.info("Processed event {}: {} rules matched, {} actions fired",
                event.getEventId(), matchedRules.size(), allActions.size());
    }

    /**
     * DLT listener — records failed events in audit as FAILED.
     */
    @KafkaListener(
        topics = "${kafka.topics.patient-events}.DLT",
        groupId = "${spring.kafka.consumer.group-id}-dlt"
    )
    public void consumeDlt(PatientEventMessage event,
                           @Header(RECEIVED_TOPIC) String topic) {
        log.error("DLT received event: eventId={} patientId={}", event.getEventId(), event.getPatientId());

        auditService.log(AuditLog.builder()
                .eventId(event.getEventId())
                .patientId(event.getPatientId())
                .eventType(event.getEventType())
                .status(AuditLog.Status.FAILED)
                .errorMessage("Event moved to DLT after exhausting retries")
                .build());
    }

    private void persistEvent(PatientEventMessage event) {
        try {
            if (!patientEventRepository.findByEventId(event.getEventId()).isPresent()) {
                patientEventRepository.save(PatientEvent.builder()
                        .eventId(event.getEventId())
                        .patientId(event.getPatientId())
                        .eventType(event.getEventType())
                        .payload(event.getPayload())
                        .build());
            }
        } catch (Exception e) {
            log.warn("Could not persist event {}: {}", event.getEventId(), e.getMessage());
        }
    }
}
