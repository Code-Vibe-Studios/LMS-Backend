package com.example.lms.academic.batch.controller;

import com.example.lms.academic.batch.dto.CreateBatchRequest;
import com.example.lms.academic.batch.service.BatchService;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Institute Admin Batches")
@RestController
@RequestMapping("/api/v1/institute-admin/batches")
public class InstituteAdminBatchController {

    private final BatchService batchService;

    public InstituteAdminBatchController(BatchService batchService) {
        this.batchService = batchService;
    }

    @Operation(summary = "Create batch")
    @PostMapping
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<?>> createBatch(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateBatchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Batch created successfully",
                        batchService.createBatch(authenticatedUser.instituteId(), request)
                ));
    }

    @Operation(summary = "List batches")
    @GetMapping
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> getBatches(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return ApiResponse.success(
                "Batches fetched successfully",
                batchService.getInstituteBatches(authenticatedUser.instituteId())
        );
    }
}
