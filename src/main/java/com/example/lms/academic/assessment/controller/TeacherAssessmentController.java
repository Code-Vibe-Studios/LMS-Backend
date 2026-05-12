package com.example.lms.academic.assessment.controller;

import com.example.lms.academic.assessment.dto.CreateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.dto.CreateAssessmentRequest;
import com.example.lms.academic.assessment.dto.EvaluateAssessmentAttemptRequest;
import com.example.lms.academic.assessment.dto.UpdateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.dto.UpdateAssessmentRequest;
import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.service.AssessmentTeacherService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Teacher Assessments")
@Validated
@RestController
@RequestMapping("/api/v1/teacher/assessments")
public class TeacherAssessmentController {

    private final AssessmentTeacherService assessmentTeacherService;

    public TeacherAssessmentController(AssessmentTeacherService assessmentTeacherService) {
        this.assessmentTeacherService = assessmentTeacherService;
    }

    @Operation(summary = "Create assessment")
    @PostMapping
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<?>> createAssessment(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateAssessmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Assessment created successfully",
                        assessmentTeacherService.createAssessment(authenticatedUser, request)));
    }

    @Operation(summary = "List teacher assessments")
    @GetMapping
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> getAssessments(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) AssessmentStatus status,
            @RequestParam(required = false) String title,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.success(
                "Assessments fetched successfully",
                assessmentTeacherService.listAssessments(authenticatedUser, courseId, batchId, status, title, page, size));
    }

    @Operation(summary = "Get assessment detail")
    @GetMapping("/{assessmentId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> getAssessment(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId) {
        return ApiResponse.success(
                "Assessment fetched successfully",
                assessmentTeacherService.getAssessment(authenticatedUser, assessmentId));
    }

    @Operation(summary = "Update draft assessment")
    @PutMapping("/{assessmentId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> updateAssessment(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId,
            @Valid @RequestBody UpdateAssessmentRequest request) {
        return ApiResponse.success(
                "Assessment updated successfully",
                assessmentTeacherService.updateAssessment(authenticatedUser, assessmentId, request));
    }

    @Operation(summary = "Add question to assessment")
    @PostMapping("/{assessmentId}/questions")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<?>> addQuestion(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId,
            @Valid @RequestBody CreateAssessmentQuestionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Question added successfully",
                        assessmentTeacherService.addQuestion(authenticatedUser, assessmentId, request)));
    }

    @Operation(summary = "Update draft question")
    @PutMapping("/{assessmentId}/questions/{questionId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> updateQuestion(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId,
            @PathVariable Long questionId,
            @Valid @RequestBody UpdateAssessmentQuestionRequest request) {
        return ApiResponse.success(
                "Question updated successfully",
                assessmentTeacherService.updateQuestion(authenticatedUser, assessmentId, questionId, request));
    }

    @Operation(summary = "Publish assessment")
    @PostMapping("/{assessmentId}/publish")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> publishAssessment(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId) {
        return ApiResponse.success(
                "Assessment published successfully",
                assessmentTeacherService.publishAssessment(authenticatedUser, assessmentId));
    }

    @Operation(summary = "Close assessment")
    @PostMapping("/{assessmentId}/close")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> closeAssessment(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId) {
        return ApiResponse.success(
                "Assessment closed successfully",
                assessmentTeacherService.closeAssessment(authenticatedUser, assessmentId));
    }

    @Operation(summary = "List assessment submissions")
    @GetMapping("/{assessmentId}/submissions")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> getSubmissions(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId,
            @RequestParam(required = false) AssessmentAttemptStatus status,
            @RequestParam(required = false) String studentSearch,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.success(
                "Assessment submissions fetched successfully",
                assessmentTeacherService.listSubmissions(
                        authenticatedUser,
                        assessmentId,
                        status,
                        studentSearch,
                        page,
                        size));
    }

    @Operation(summary = "Get submission detail")
    @GetMapping("/{assessmentId}/submissions/{attemptId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> getSubmission(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId,
            @PathVariable Long attemptId) {
        return ApiResponse.success(
                "Assessment submission fetched successfully",
                assessmentTeacherService.getSubmission(authenticatedUser, assessmentId, attemptId));
    }

    @Operation(summary = "Evaluate subjective submission answers")
    @PostMapping("/{assessmentId}/submissions/{attemptId}/evaluate")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> evaluateSubmission(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId,
            @PathVariable Long attemptId,
            @Valid @RequestBody EvaluateAssessmentAttemptRequest request) {
        return ApiResponse.success(
                "Submission evaluated successfully",
                assessmentTeacherService.evaluateSubmission(authenticatedUser, assessmentId, attemptId, request));
    }

    @Operation(summary = "Release assessment results")
    @PostMapping("/{assessmentId}/release-results")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> releaseResults(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId) {
        return ApiResponse.success(
                "Assessment results released successfully",
                assessmentTeacherService.releaseResults(authenticatedUser, assessmentId));
    }
}
