package com.example.lms.academic.batch.controller;

import com.example.lms.academic.batch.dto.AssignStudentsRequest;
import com.example.lms.academic.batch.dto.AssignTeachersRequest;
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
import org.springframework.web.bind.annotation.PathVariable;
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
    @PreAuthorize("hasRole('INSTITUTE_ADMIN')")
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
    @PreAuthorize("hasRole('INSTITUTE_ADMIN')")
    public ApiResponse<?> getBatches(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return ApiResponse.success(
                "Batches fetched successfully",
                batchService.getInstituteBatches(authenticatedUser.instituteId())
        );
    }

    @Operation(summary = "Assign teachers to batch")
    @PostMapping("/{id}/assign-teachers")
    @PreAuthorize("hasRole('INSTITUTE_ADMIN')")
    public ApiResponse<?> assignTeachers(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id,
            @Valid @RequestBody AssignTeachersRequest request) {
        return ApiResponse.success(
                "Teachers assigned successfully",
                batchService.assignTeachers(authenticatedUser.instituteId(), id, request)
        );
    }

    @Operation(summary = "Assign students to batch")
    @PostMapping("/{id}/assign-students")
    @PreAuthorize("hasRole('INSTITUTE_ADMIN')")
    public ApiResponse<?> assignStudents(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id,
            @Valid @RequestBody AssignStudentsRequest request) {
        return ApiResponse.success(
                "Students assigned successfully",
                batchService.assignStudents(authenticatedUser.instituteId(), id, request)
        );
    }
}
