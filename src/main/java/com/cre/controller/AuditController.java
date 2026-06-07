package com.cre.controller;

import com.cre.audit.AuditService;
import com.cre.dto.response.ApiResponse;
import com.cre.dto.response.AuditLogResponse;
import com.cre.dto.response.TriggeredActionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/audit")
@RequiredArgsConstructor
@Tag(name = "Audit & Observability", description = "Query audit logs and triggered actions")
public class AuditController {

    private final AuditService auditService;

    @GetMapping("/logs")
    @Operation(summary = "Get paginated audit logs")
    public ResponseEntity<ApiResponse<Page<AuditLogResponse>>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(auditService.getAuditLogs(PageRequest.of(page, size))));
    }

    @GetMapping("/logs/patient/{patientId}")
    @Operation(summary = "Get audit logs for a specific patient")
    public ResponseEntity<ApiResponse<List<AuditLogResponse>>> getAuditLogsForPatient(
            @PathVariable String patientId) {
        return ResponseEntity.ok(ApiResponse.ok(auditService.getAuditLogsForPatient(patientId)));
    }

    @GetMapping("/actions")
    @Operation(summary = "Get paginated triggered actions")
    public ResponseEntity<ApiResponse<Page<TriggeredActionResponse>>> getTriggeredActions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(auditService.getTriggeredActions(PageRequest.of(page, size))));
    }

    @GetMapping("/actions/patient/{patientId}")
    @Operation(summary = "Get triggered actions for a specific patient")
    public ResponseEntity<ApiResponse<List<TriggeredActionResponse>>> getTriggeredActionsForPatient(
            @PathVariable String patientId) {
        return ResponseEntity.ok(ApiResponse.ok(auditService.getTriggeredActionsForPatient(patientId)));
    }
}
