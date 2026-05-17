package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.dto.AssessmentResultReleaseResponse;
import com.example.lms.academic.assessment.dto.AssessmentResultResponse;
import com.example.lms.academic.assessment.dto.AssessmentSubmissionDetailResponse;
import com.example.lms.academic.assessment.dto.AssessmentSubmissionSummaryResponse;
import com.example.lms.academic.assessment.dto.AssessmentSummaryResponse;
import com.example.lms.academic.assessment.dto.BulkPublishResultsRequest;
import com.example.lms.academic.assessment.dto.CloseAssessmentRequest;
import com.example.lms.academic.assessment.dto.CreateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.dto.CreateAssessmentRequest;
import com.example.lms.academic.assessment.dto.EmailNotificationRequest;
import com.example.lms.academic.assessment.dto.EmailNotificationResponse;
import com.example.lms.academic.assessment.dto.EvaluationRequest;
import com.example.lms.academic.assessment.dto.EvaluateAssessmentAttemptRequest;
import com.example.lms.academic.assessment.dto.PageResponse;
import com.example.lms.academic.assessment.dto.PublishAssessmentRequest;
import com.example.lms.academic.assessment.dto.PublishResultRequest;
import com.example.lms.academic.assessment.dto.ReorderAssessmentQuestionsRequest;
import com.example.lms.academic.assessment.dto.TeacherAssessmentDetailResponse;
import com.example.lms.academic.assessment.dto.UpdateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.dto.UpdateAssessmentRequest;
import com.example.lms.academic.assessment.dto.AssessmentAnalyticsResponse;
import com.example.lms.academic.assessment.email.AssessmentEmailDispatchSummary;
import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.enums.AssessmentType;
import com.example.lms.security.service.AuthenticatedUser;
import java.time.Instant;
import java.util.List;

public interface AssessmentTeacherService {

    TeacherAssessmentDetailResponse createAssessment(AuthenticatedUser currentUser, CreateAssessmentRequest request);

    PageResponse<AssessmentSummaryResponse> listAssessments(
            AuthenticatedUser currentUser,
            Long courseId,
            Long batchId,
            AssessmentStatus status,
            AssessmentType assessmentType,
            Instant fromDate,
            Instant toDate,
            String search,
            int page,
            int size);

    TeacherAssessmentDetailResponse getAssessment(AuthenticatedUser currentUser, Long assessmentId);

    TeacherAssessmentDetailResponse updateAssessment(
            AuthenticatedUser currentUser,
            Long assessmentId,
            UpdateAssessmentRequest request);

    TeacherAssessmentDetailResponse addQuestion(
            AuthenticatedUser currentUser,
            Long assessmentId,
            CreateAssessmentQuestionRequest request);

    TeacherAssessmentDetailResponse updateQuestion(
            AuthenticatedUser currentUser,
            Long assessmentId,
            Long questionId,
            UpdateAssessmentQuestionRequest request);

    TeacherAssessmentDetailResponse publishAssessment(AuthenticatedUser currentUser, Long assessmentId);

    TeacherAssessmentDetailResponse publishAssessment(
            AuthenticatedUser currentUser,
            Long assessmentId,
            PublishAssessmentRequest request);

    TeacherAssessmentDetailResponse closeAssessment(AuthenticatedUser currentUser, Long assessmentId);

    TeacherAssessmentDetailResponse closeAssessment(
            AuthenticatedUser currentUser,
            Long assessmentId,
            CloseAssessmentRequest request);

    TeacherAssessmentDetailResponse archiveAssessment(AuthenticatedUser currentUser, Long assessmentId);

    TeacherAssessmentDetailResponse duplicateAssessment(AuthenticatedUser currentUser, Long assessmentId);

    TeacherAssessmentDetailResponse deleteQuestion(
            AuthenticatedUser currentUser,
            Long assessmentId,
            Long questionId);

    TeacherAssessmentDetailResponse reorderQuestions(
            AuthenticatedUser currentUser,
            Long assessmentId,
            ReorderAssessmentQuestionsRequest request);

    PageResponse<AssessmentSubmissionSummaryResponse> listSubmissions(
            AuthenticatedUser currentUser,
            Long assessmentId,
            AssessmentAttemptStatus status,
            String studentSearch,
            int page,
            int size);

    AssessmentSubmissionDetailResponse getSubmission(
            AuthenticatedUser currentUser,
            Long assessmentId,
            Long attemptId);

    AssessmentSubmissionDetailResponse evaluateSubmission(
            AuthenticatedUser currentUser,
            Long assessmentId,
            Long attemptId,
            EvaluateAssessmentAttemptRequest request);

    AssessmentSubmissionDetailResponse getSubmissionByAttempt(
            AuthenticatedUser currentUser,
            Long attemptId);

    AssessmentSubmissionDetailResponse evaluateSubmissionByAttempt(
            AuthenticatedUser currentUser,
            Long attemptId,
            EvaluationRequest request);

    AssessmentResultReleaseResponse releaseResults(AuthenticatedUser currentUser, Long assessmentId);

    AssessmentResultResponse publishResult(
            AuthenticatedUser currentUser,
            Long attemptId,
            PublishResultRequest request);

    AssessmentResultReleaseResponse bulkPublishResults(
            AuthenticatedUser currentUser,
            Long assessmentId,
            BulkPublishResultsRequest request);

    AssessmentAnalyticsResponse getTeacherAnalytics(AuthenticatedUser currentUser, Long assessmentId);

    List<EmailNotificationResponse> getEmailNotifications(AuthenticatedUser currentUser, Long assessmentId);

    AssessmentEmailDispatchSummary sendReminder(
            AuthenticatedUser currentUser,
            Long assessmentId,
            EmailNotificationRequest request);
}
