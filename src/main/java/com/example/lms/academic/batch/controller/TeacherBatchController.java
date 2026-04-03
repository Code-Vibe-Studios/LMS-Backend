package com.example.lms.academic.batch.controller;

import com.example.lms.academic.batch.service.BatchService;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Teacher Batches")
@RestController
@RequestMapping("/api/v1/teacher/batches")
public class TeacherBatchController {

    private final BatchService batchService;

    public TeacherBatchController(BatchService batchService) {
        this.batchService = batchService;
    }

    @Operation(summary = "List assigned batches for teacher")
    @GetMapping
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> getAssignedBatches(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return ApiResponse.success(
                "Assigned batches fetched successfully",
                batchService.getAssignedBatchesForTeacher(authenticatedUser.instituteId(), authenticatedUser.id())
        );
    }
}
