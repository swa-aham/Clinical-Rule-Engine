package com.cre.controller;

import com.cre.dto.request.CriteriaRequest;
import com.cre.dto.response.ApiResponse;
import com.cre.dto.response.CriteriaResponse;
import com.cre.service.CriteriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/criteria")
@RequiredArgsConstructor
@Tag(name = "Criteria Management", description = "Create and manage reusable clinical criteria")
public class CriteriaController {

    private final CriteriaService criteriaService;

    @PostMapping
    @Operation(summary = "Create a new criterion")
    public ResponseEntity<ApiResponse<CriteriaResponse>> create(@Valid @RequestBody CriteriaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Criteria created", criteriaService.create(req)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing criterion")
    public ResponseEntity<ApiResponse<CriteriaResponse>> update(
            @PathVariable Long id, @Valid @RequestBody CriteriaRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Criteria updated", criteriaService.update(id, req)));
    }

    @GetMapping
    @Operation(summary = "List all criteria")
    public ResponseEntity<ApiResponse<List<CriteriaResponse>>> findAll() {
        return ResponseEntity.ok(ApiResponse.ok(criteriaService.findAll()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get criteria by ID")
    public ResponseEntity<ApiResponse<CriteriaResponse>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(criteriaService.findByIdResponse(id)));
    }
}
