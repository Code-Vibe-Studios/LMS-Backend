package com.example.lms.academic.assessment.controller;

import com.example.lms.academic.assessment.dto.SaveAnswerRequest;
import com.example.lms.academic.assessment.service.AssessmentStudentService;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Student Assessment Attempts")
@Validated
@RestController
@RequestMapping("/api/v1/student")
public class StudentAssessmentAttemptController {

    private final AssessmentStudentService assessmentStudentService;

    public StudentAssessmentAttemptController(AssessmentStudentService assessmentStudentService) {
        this.assessmentStudentService = assessmentStudentService;
    }

    @Operation(summary = "Save answer for an attempt")
    @PostMapping("/attempts/{attemptId}/save-answer")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> saveAnswer(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long attemptId,
            @Valid @RequestBody SaveAnswerRequest request) {
        return ApiResponse.success(
                "Answer saved successfully",
                assessmentStudentService.saveAnswer(authenticatedUser, attemptId, request));
    }

    @Operation(summary = "Submit assessment attempt")
    @PostMapping("/attempts/{attemptId}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> submitAttempt(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long attemptId) {
        return ApiResponse.success(
                "Assessment submitted successfully",
                assessmentStudentService.submitAttempt(authenticatedUser, attemptId));
    }

    @Operation(summary = "Get published result for attempt")
    @GetMapping("/results/{attemptId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> getResult(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long attemptId) {
        return ApiResponse.success(
                "Assessment result fetched successfully",
                assessmentStudentService.getResultByAttempt(authenticatedUser, attemptId));
    }
}
