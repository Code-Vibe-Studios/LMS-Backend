package com.example.lms.academic.assessment.controller;

import com.example.lms.academic.assessment.dto.SaveAssessmentAnswersRequest;
import com.example.lms.academic.assessment.dto.SubmitAssessmentRequest;
import com.example.lms.academic.assessment.service.AssessmentStudentService;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Student Assessments")
@Validated
@RestController
@RequestMapping("/api/v1/student/assessments")
public class StudentAssessmentController {

    private final AssessmentStudentService assessmentStudentService;

    public StudentAssessmentController(AssessmentStudentService assessmentStudentService) {
        this.assessmentStudentService = assessmentStudentService;
    }

    @Operation(summary = "List student assessments")
    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> getAssessments(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) String title,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.success(
                "Assessments fetched successfully",
                assessmentStudentService.listAssessments(authenticatedUser, courseId, batchId, title, page, size));
    }

    @Operation(summary = "Get student assessment detail")
    @GetMapping("/{assessmentId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> getAssessment(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId) {
        return ApiResponse.success(
                "Assessment fetched successfully",
                assessmentStudentService.getAssessment(authenticatedUser, assessmentId));
    }

    @Operation(summary = "Start or resume assessment attempt")
    @PostMapping("/{assessmentId}/start")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<?>> startAttempt(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Assessment attempt started successfully",
                        assessmentStudentService.startAttempt(authenticatedUser, assessmentId)));
    }

    @Operation(summary = "Save answers incrementally")
    @PostMapping("/{assessmentId}/answers")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> saveAnswers(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId,
            @Valid @RequestBody SaveAssessmentAnswersRequest request) {
        return ApiResponse.success(
                "Answers saved successfully",
                assessmentStudentService.saveAnswers(authenticatedUser, assessmentId, request));
    }

    @Operation(summary = "Submit assessment")
    @PostMapping("/{assessmentId}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> submitAssessment(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId,
            @Valid @RequestBody SubmitAssessmentRequest request) {
        return ApiResponse.success(
                "Assessment submitted successfully",
                assessmentStudentService.submitAssessment(authenticatedUser, assessmentId, request));
    }

    @Operation(summary = "Get attempt detail and status")
    @GetMapping("/{assessmentId}/attempts/{attemptId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> getAttempt(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId,
            @PathVariable Long attemptId) {
        return ApiResponse.success(
                "Assessment attempt fetched successfully",
                assessmentStudentService.getAttempt(authenticatedUser, assessmentId, attemptId));
    }

    @Operation(summary = "Get final assessment result")
    @GetMapping("/{assessmentId}/result")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> getResult(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId) {
        return ApiResponse.success(
                "Assessment result fetched successfully",
                assessmentStudentService.getResult(authenticatedUser, assessmentId));
    }
}
