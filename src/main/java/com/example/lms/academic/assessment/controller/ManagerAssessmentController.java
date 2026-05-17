package com.example.lms.academic.assessment.controller;

import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.service.AssessmentInstituteAdminService;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Manager Assessments")
@Validated
@RestController
@RequestMapping("/api/v1/manager/assessments")
public class ManagerAssessmentController {

    private final AssessmentInstituteAdminService assessmentInstituteAdminService;

    public ManagerAssessmentController(AssessmentInstituteAdminService assessmentInstituteAdminService) {
        this.assessmentInstituteAdminService = assessmentInstituteAdminService;
    }

    @Operation(summary = "Get manager assessment analytics summary")
    @GetMapping("/analytics")
    @PreAuthorize("hasRole('MANAGER')")
    public ApiResponse<?> getAnalyticsSummary(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) AssessmentStatus status,
            @RequestParam(required = false) String title,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.success(
                "Manager assessment analytics fetched successfully",
                assessmentInstituteAdminService.getOverview(
                        authenticatedUser,
                        courseId,
                        batchId,
                        teacherId,
                        status,
                        title,
                        page,
                        size));
    }
}
