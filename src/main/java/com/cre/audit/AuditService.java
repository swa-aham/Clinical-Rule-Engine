package com.cre.audit;

import com.cre.dto.response.AuditLogResponse;
import com.cre.dto.response.TriggeredActionResponse;
import com.cre.entity.AuditLog;
import com.cre.repository.AuditLogRepository;
import com.cre.repository.TriggeredActionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final TriggeredActionRepository triggeredActionRepository;

    @Transactional
    public void log(AuditLog auditLog) {
        auditLogRepository.save(auditLog);
    }

    public Page<AuditLogResponse> getAuditLogs(Pageable pageable) {
        return auditLogRepository.findAllByOrderByProcessedAtDesc(pageable)
                .map(this::toResponse);
    }

    public List<AuditLogResponse> getAuditLogsForPatient(String patientId) {
        return auditLogRepository.findByPatientIdOrderByProcessedAtDesc(patientId)
                .stream().map(this::toResponse).toList();
    }

    public Page<TriggeredActionResponse> getTriggeredActions(Pageable pageable) {
        return triggeredActionRepository.findAllByOrderByTriggeredAtDesc(pageable)
                .map(ta -> TriggeredActionResponse.builder()
                        .id(ta.getId())
                        .eventId(ta.getEventId())
                        .patientId(ta.getPatientId())
                        .ruleId(ta.getRuleId())
                        .ruleName(ta.getRuleName())
                        .actionType(ta.getActionType())
                        .actionValue(ta.getActionValue())
                        .triggeredAt(ta.getTriggeredAt())
                        .build());
    }

    public List<TriggeredActionResponse> getTriggeredActionsForPatient(String patientId) {
        return triggeredActionRepository.findByPatientIdOrderByTriggeredAtDesc(patientId)
                .stream().map(ta -> TriggeredActionResponse.builder()
                        .id(ta.getId())
                        .eventId(ta.getEventId())
                        .patientId(ta.getPatientId())
                        .ruleId(ta.getRuleId())
                        .ruleName(ta.getRuleName())
                        .actionType(ta.getActionType())
                        .actionValue(ta.getActionValue())
                        .triggeredAt(ta.getTriggeredAt())
                        .build())
                .toList();
    }

    private AuditLogResponse toResponse(AuditLog al) {
        return AuditLogResponse.builder()
                .id(al.getId())
                .eventId(al.getEventId())
                .patientId(al.getPatientId())
                .eventType(al.getEventType())
                .rulesEvaluated(al.getRulesEvaluated())
                .rulesMatched(al.getRulesMatched())
                .matchedRules(al.getMatchedRules())
                .actionsFired(al.getActionsFired())
                .status(al.getStatus())
                .errorMessage(al.getErrorMessage())
                .processedAt(al.getProcessedAt())
                .build();
    }
}
