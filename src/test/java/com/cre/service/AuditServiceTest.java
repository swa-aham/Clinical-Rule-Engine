package com.cre.service;

import com.cre.audit.AuditService;
import com.cre.dto.response.AuditLogResponse;
import com.cre.dto.response.TriggeredActionResponse;
import com.cre.entity.AuditLog;
import com.cre.entity.TriggeredAction;
import com.cre.repository.AuditLogRepository;
import com.cre.repository.TriggeredActionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuditService Tests")
class AuditServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private TriggeredActionRepository triggeredActionRepository;

    @InjectMocks
    private AuditService auditService;

    @Test
    @DisplayName("log() saves AuditLog entity")
    void log_saves_audit_log() {
        AuditLog al = AuditLog.builder()
                .eventId("E1").patientId("P1").eventType("VITALS")
                .rulesEvaluated(2).rulesMatched(1).actionsFired(1)
                .status(AuditLog.Status.PROCESSED).build();

        when(auditLogRepository.save(al)).thenReturn(al);
        auditService.log(al);
        verify(auditLogRepository).save(al);
    }

    @Test
    @DisplayName("getAuditLogs returns paginated response")
    void get_audit_logs_paginated() {
        AuditLog al = AuditLog.builder()
                .id(1L).eventId("E1").patientId("P1").eventType("VITALS")
                .rulesEvaluated(1).rulesMatched(1).matchedRules("Rule A")
                .actionsFired(1).status(AuditLog.Status.PROCESSED)
                .processedAt(LocalDateTime.now()).build();

        PageRequest pr = PageRequest.of(0, 10);
        when(auditLogRepository.findAllByOrderByProcessedAtDesc(pr))
                .thenReturn(new PageImpl<>(List.of(al)));

        Page<AuditLogResponse> page = auditService.getAuditLogs(pr);

        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).getEventId()).isEqualTo("E1");
        assertThat(page.getContent().get(0).getMatchedRules()).isEqualTo("Rule A");
        assertThat(page.getContent().get(0).getStatus()).isEqualTo(AuditLog.Status.PROCESSED);
    }

    @Test
    @DisplayName("getAuditLogsForPatient returns patient-filtered list")
    void get_audit_logs_for_patient() {
        AuditLog al = AuditLog.builder()
                .id(2L).eventId("E2").patientId("P99").eventType("LAB_RESULT")
                .rulesMatched(0).actionsFired(0)
                .status(AuditLog.Status.PROCESSED)
                .processedAt(LocalDateTime.now()).build();

        when(auditLogRepository.findByPatientIdOrderByProcessedAtDesc("P99"))
                .thenReturn(List.of(al));

        List<AuditLogResponse> result = auditService.getAuditLogsForPatient("P99");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getPatientId()).isEqualTo("P99");
        assertThat(result.get(0).getRulesMatched()).isEqualTo(0);
    }

    @Test
    @DisplayName("getTriggeredActions returns paginated triggered actions")
    void get_triggered_actions_paginated() {
        TriggeredAction ta = TriggeredAction.builder()
                .id(1L).eventId("E1").patientId("P1")
                .ruleId(10L).ruleName("Hypertension CPT Rule")
                .actionType("ADD_CPT_CODE").actionValue("3077F")
                .triggeredAt(LocalDateTime.now()).build();

        PageRequest pr = PageRequest.of(0, 10);
        when(triggeredActionRepository.findAllByOrderByTriggeredAtDesc(pr))
                .thenReturn(new PageImpl<>(List.of(ta)));

        Page<TriggeredActionResponse> page = auditService.getTriggeredActions(pr);

        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).getActionType()).isEqualTo("ADD_CPT_CODE");
        assertThat(page.getContent().get(0).getActionValue()).isEqualTo("3077F");
        assertThat(page.getContent().get(0).getRuleName()).isEqualTo("Hypertension CPT Rule");
    }

    @Test
    @DisplayName("getTriggeredActionsForPatient filters by patientId")
    void get_triggered_actions_for_patient() {
        TriggeredAction ta = TriggeredAction.builder()
                .id(5L).eventId("E5").patientId("P5")
                .ruleId(2L).ruleName("HbA1c Alert")
                .actionType("CREATE_ALERT").actionValue("High HbA1c")
                .triggeredAt(LocalDateTime.now()).build();

        when(triggeredActionRepository.findByPatientIdOrderByTriggeredAtDesc("P5"))
                .thenReturn(List.of(ta));

        List<TriggeredActionResponse> result = auditService.getTriggeredActionsForPatient("P5");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getPatientId()).isEqualTo("P5");
        assertThat(result.get(0).getActionType()).isEqualTo("CREATE_ALERT");
    }

    @Test
    @DisplayName("FAILED status audit log is persisted correctly")
    void failed_audit_log_persisted() {
        AuditLog failedLog = AuditLog.builder()
                .eventId("FAIL-001").patientId("P-ERR").eventType("VITALS")
                .status(AuditLog.Status.FAILED)
                .errorMessage("Event moved to DLT after exhausting retries")
                .build();

        when(auditLogRepository.save(any())).thenReturn(failedLog);
        auditService.log(failedLog);
        verify(auditLogRepository).save(argThat(log ->
                log.getStatus() == AuditLog.Status.FAILED &&
                "FAIL-001".equals(log.getEventId())));
    }
}
