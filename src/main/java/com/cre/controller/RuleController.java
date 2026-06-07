package com.cre.controller;

import com.cre.dto.request.RuleRequest;
import com.cre.dto.response.ApiResponse;
import com.cre.dto.response.RuleResponse;
import com.cre.service.RuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/rules")
@RequiredArgsConstructor
@Tag(name = "Rule Management", description = "Build and manage dynamic clinical rules")
public class RuleController {

    private final RuleService ruleService;

    @PostMapping
    @Operation(summary = "Create a new rule (starts inactive)")
    public ResponseEntity<ApiResponse<RuleResponse>> create(@Valid @RequestBody RuleRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Rule created", ruleService.create(req)));
    }

    @PatchMapping("/{id}/activate")
    @Operation(summary = "Activate a rule so it is evaluated against incoming events")
    public ResponseEntity<ApiResponse<RuleResponse>> activate(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Rule activated", ruleService.activate(id)));
    }

    @PatchMapping("/{id}/deactivate")
    @Operation(summary = "Deactivate a rule")
    public ResponseEntity<ApiResponse<RuleResponse>> deactivate(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Rule deactivated", ruleService.deactivate(id)));
    }

    @GetMapping
    @Operation(summary = "List all rules")
    public ResponseEntity<ApiResponse<List<RuleResponse>>> findAll() {
        return ResponseEntity.ok(ApiResponse.ok(ruleService.findAll()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a rule by ID")
    public ResponseEntity<ApiResponse<RuleResponse>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(ruleService.findByIdResponse(id)));
    }
}
