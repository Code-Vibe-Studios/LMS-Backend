package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.dto.AssessmentResultReleaseResponse;
import com.example.lms.academic.assessment.dto.AssessmentSubmissionDetailResponse;
import com.example.lms.academic.assessment.dto.AssessmentSubmissionSummaryResponse;
import com.example.lms.academic.assessment.dto.AssessmentSummaryResponse;
import com.example.lms.academic.assessment.dto.CreateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.dto.CreateAssessmentRequest;
import com.example.lms.academic.assessment.dto.EvaluateAssessmentAttemptRequest;
import com.example.lms.academic.assessment.dto.PageResponse;
import com.example.lms.academic.assessment.dto.TeacherAssessmentDetailResponse;
import com.example.lms.academic.assessment.dto.UpdateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.dto.UpdateAssessmentRequest;
import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.security.service.AuthenticatedUser;

public interface AssessmentTeacherService {

    TeacherAssessmentDetailResponse createAssessment(AuthenticatedUser currentUser, CreateAssessmentRequest request);

    PageResponse<AssessmentSummaryResponse> listAssessments(
            AuthenticatedUser currentUser,
            Long courseId,
            Long batchId,
            AssessmentStatus status,
            String title,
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

    TeacherAssessmentDetailResponse closeAssessment(AuthenticatedUser currentUser, Long assessmentId);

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

    AssessmentResultReleaseResponse releaseResults(AuthenticatedUser currentUser, Long assessmentId);
}
