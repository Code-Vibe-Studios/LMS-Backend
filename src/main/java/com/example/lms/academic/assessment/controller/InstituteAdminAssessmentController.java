package com.example.lms.academic.assessment.controller;

import com.example.lms.academic.assessment.enums.AssessmentEvaluationStatus;
import com.example.lms.academic.assessment.enums.AssessmentResultStatus;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Institute Admin Assessments")
@Validated
@RestController
@RequestMapping("/api/v1/institute-admin/assessments")
public class InstituteAdminAssessmentController {

    private final AssessmentInstituteAdminService assessmentInstituteAdminService;

    public InstituteAdminAssessmentController(AssessmentInstituteAdminService assessmentInstituteAdminService) {
        this.assessmentInstituteAdminService = assessmentInstituteAdminService;
    }

    @Operation(summary = "Get institute assessment overview")
    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> getOverview(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) AssessmentStatus status,
            @RequestParam(required = false) String title,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.success(
                "Assessment overview fetched successfully",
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

    @Operation(summary = "Get institute assessment results")
    @GetMapping("/results")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> getResults(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) AssessmentStatus status,
            @RequestParam(required = false) AssessmentResultStatus resultStatus,
            @RequestParam(required = false) AssessmentEvaluationStatus evaluationStatus,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.success(
                "Assessment results fetched successfully",
                assessmentInstituteAdminService.getResults(
                        authenticatedUser,
                        courseId,
                        batchId,
                        teacherId,
                        status,
                        resultStatus,
                        evaluationStatus,
                        page,
                        size));
    }

    @Operation(summary = "Get assessment analytics")
    @GetMapping("/{assessmentId}/analytics")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> getAnalytics(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId) {
        return ApiResponse.success(
                "Assessment analytics fetched successfully",
                assessmentInstituteAdminService.getAnalytics(authenticatedUser, assessmentId));
    }

    @Operation(summary = "Get institute assessment analytics summary")
    @GetMapping("/analytics")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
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
                "Institute assessment analytics fetched successfully",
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
