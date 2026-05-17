package com.example.lms.academic.assessment.controller;

import com.example.lms.academic.assessment.dto.CreateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.dto.CreateAssessmentRequest;
import com.example.lms.academic.assessment.dto.CloseAssessmentRequest;
import com.example.lms.academic.assessment.dto.EmailNotificationRequest;
import com.example.lms.academic.assessment.dto.EvaluateAssessmentAttemptRequest;
import com.example.lms.academic.assessment.dto.PublishAssessmentRequest;
import com.example.lms.academic.assessment.dto.ReorderAssessmentQuestionsRequest;
import com.example.lms.academic.assessment.dto.UpdateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.dto.UpdateAssessmentRequest;
import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.enums.AssessmentType;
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
import org.springframework.format.annotation.DateTimeFormat;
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
import java.time.Instant;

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
            @RequestParam(required = false) AssessmentType assessmentType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toDate,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String title,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.success(
                "Assessments fetched successfully",
                assessmentTeacherService.listAssessments(
                        authenticatedUser,
                        courseId,
                        batchId,
                        status,
                        assessmentType,
                        fromDate,
                        toDate,
                        search != null ? search : title,
                        page,
                        size));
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
            @PathVariable Long assessmentId,
            @RequestBody(required = false) PublishAssessmentRequest request) {
        return ApiResponse.success(
                "Assessment published successfully",
                assessmentTeacherService.publishAssessment(authenticatedUser, assessmentId, request));
    }

    @Operation(summary = "Close assessment")
    @PostMapping("/{assessmentId}/close")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> closeAssessment(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId,
            @RequestBody(required = false) CloseAssessmentRequest request) {
        return ApiResponse.success(
                "Assessment closed successfully",
                assessmentTeacherService.closeAssessment(authenticatedUser, assessmentId, request));
    }

    @Operation(summary = "Archive assessment")
    @PostMapping("/{assessmentId}/archive")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> archiveAssessment(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId) {
        return ApiResponse.success(
                "Assessment archived successfully",
                assessmentTeacherService.archiveAssessment(authenticatedUser, assessmentId));
    }

    @Operation(summary = "Duplicate assessment")
    @PostMapping("/{assessmentId}/duplicate")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> duplicateAssessment(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId) {
        return ApiResponse.success(
                "Assessment duplicated successfully",
                assessmentTeacherService.duplicateAssessment(authenticatedUser, assessmentId));
    }

    @Operation(summary = "Delete draft question")
    @DeleteMapping("/{assessmentId}/questions/{questionId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> deleteQuestion(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId,
            @PathVariable Long questionId) {
        return ApiResponse.success(
                "Question deleted successfully",
                assessmentTeacherService.deleteQuestion(authenticatedUser, assessmentId, questionId));
    }

    @Operation(summary = "Reorder assessment questions")
    @PutMapping("/{assessmentId}/questions/reorder")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> reorderQuestions(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId,
            @Valid @RequestBody ReorderAssessmentQuestionsRequest request) {
        return ApiResponse.success(
                "Questions reordered successfully",
                assessmentTeacherService.reorderQuestions(authenticatedUser, assessmentId, request));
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

    @Operation(summary = "Get assessment analytics")
    @GetMapping("/{assessmentId}/analytics")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> getAnalytics(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId) {
        return ApiResponse.success(
                "Assessment analytics fetched successfully",
                assessmentTeacherService.getTeacherAnalytics(authenticatedUser, assessmentId));
    }

    @Operation(summary = "List assessment email notifications")
    @GetMapping("/{assessmentId}/email-notifications")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> getEmailNotifications(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId) {
        return ApiResponse.success(
                "Assessment email notifications fetched successfully",
                assessmentTeacherService.getEmailNotifications(authenticatedUser, assessmentId));
    }

    @Operation(summary = "Send assessment reminder")
    @PostMapping("/{assessmentId}/send-reminder")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> sendReminder(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long assessmentId,
            @RequestBody(required = false) EmailNotificationRequest request) {
        return ApiResponse.success(
                "Assessment reminder queued successfully",
                assessmentTeacherService.sendReminder(authenticatedUser, assessmentId, request));
    }
}
