package com.example.lms.academic.assessment.controller;

import com.example.lms.academic.assessment.dto.BulkPublishResultsRequest;
import com.example.lms.academic.assessment.dto.EvaluationRequest;
import com.example.lms.academic.assessment.dto.PublishResultRequest;
import com.example.lms.academic.assessment.dto.UpdateQuestionRequest;
import com.example.lms.academic.assessment.dto.UpdateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.service.AssessmentTeacherService;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Teacher Assessment Attempts")
@Validated
@RestController
@RequestMapping("/api/v1/teacher")
public class TeacherAssessmentAttemptController {

    private final AssessmentTeacherService assessmentTeacherService;

    public TeacherAssessmentAttemptController(AssessmentTeacherService assessmentTeacherService) {
        this.assessmentTeacherService = assessmentTeacherService;
    }

    @Operation(summary = "Get assessment attempt detail")
    @GetMapping("/assessment-attempts/{attemptId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> getAttempt(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long attemptId) {
        return ApiResponse.success(
                "Assessment attempt fetched successfully",
                assessmentTeacherService.getSubmissionByAttempt(authenticatedUser, attemptId));
    }

    @Operation(summary = "Evaluate assessment attempt")
    @PostMapping("/assessment-attempts/{attemptId}/evaluate")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> evaluateAttempt(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long attemptId,
            @Valid @RequestBody EvaluationRequest request) {
        return ApiResponse.success(
                "Assessment attempt evaluated successfully",
                assessmentTeacherService.evaluateSubmissionByAttempt(authenticatedUser, attemptId, request));
    }

    @Operation(summary = "Publish assessment result")
    @PostMapping("/results/{attemptId}/publish")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> publishResult(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long attemptId,
            @RequestBody(required = false) PublishResultRequest request) {
        return ApiResponse.success(
                "Assessment result published successfully",
                assessmentTeacherService.publishResult(authenticatedUser, attemptId, request));
    }

    @Operation(summary = "Bulk publish assessment results")
    @PostMapping("/assessments/{assessmentId}/results/bulk-publish")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> bulkPublishResults(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId,
            @RequestBody(required = false) BulkPublishResultsRequest request) {
        return ApiResponse.success(
                "Assessment results published successfully",
                assessmentTeacherService.bulkPublishResults(authenticatedUser, assessmentId, request));
    }

    @Operation(summary = "Update question by id")
    @PutMapping("/questions/{questionId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> updateQuestionById(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long questionId,
            @RequestParam Long assessmentId,
            @Valid @RequestBody UpdateQuestionRequest request) {
        UpdateAssessmentQuestionRequest adaptedRequest = new UpdateAssessmentQuestionRequest(
                request.questionText(),
                request.questionType(),
                request.marks(),
                request.negativeMarks(),
                request.displayOrder(),
                request.required(),
                null,
                request.explanation(),
                request.options());
        return ApiResponse.success(
                "Question updated successfully",
                assessmentTeacherService.updateQuestion(
                        authenticatedUser,
                        assessmentId,
                        questionId,
                        adaptedRequest));
    }

    @Operation(summary = "Delete question by id")
    @DeleteMapping("/questions/{questionId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> deleteQuestionById(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long questionId,
            @RequestParam Long assessmentId) {
        return ApiResponse.success(
                "Question deleted successfully",
                assessmentTeacherService.deleteQuestion(authenticatedUser, assessmentId, questionId));
    }
}
