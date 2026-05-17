package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.dto.AssessmentAttemptDetailResponse;
import com.example.lms.academic.assessment.dto.AssessmentResultResponse;
import com.example.lms.academic.assessment.dto.PageResponse;
import com.example.lms.academic.assessment.dto.SaveAnswerRequest;
import com.example.lms.academic.assessment.dto.SaveAssessmentAnswersRequest;
import com.example.lms.academic.assessment.dto.StudentAssessmentDetailResponse;
import com.example.lms.academic.assessment.dto.StudentAssessmentSummaryResponse;
import com.example.lms.academic.assessment.dto.SubmitAssessmentRequest;
import com.example.lms.security.service.AuthenticatedUser;

public interface AssessmentStudentService {

    PageResponse<StudentAssessmentSummaryResponse> listAssessments(
            AuthenticatedUser currentUser,
            Long courseId,
            Long batchId,
            String title,
            int page,
            int size);

    StudentAssessmentDetailResponse getAssessment(AuthenticatedUser currentUser, Long assessmentId);

    AssessmentAttemptDetailResponse startAttempt(AuthenticatedUser currentUser, Long assessmentId);

    AssessmentAttemptDetailResponse saveAnswers(
            AuthenticatedUser currentUser,
            Long assessmentId,
            SaveAssessmentAnswersRequest request);

    AssessmentAttemptDetailResponse saveAnswer(
            AuthenticatedUser currentUser,
            Long attemptId,
            SaveAnswerRequest request);

    AssessmentAttemptDetailResponse submitAssessment(
            AuthenticatedUser currentUser,
            Long assessmentId,
            SubmitAssessmentRequest request);

    AssessmentAttemptDetailResponse submitAttempt(
            AuthenticatedUser currentUser,
            Long attemptId);

    AssessmentAttemptDetailResponse getAttempt(
            AuthenticatedUser currentUser,
            Long assessmentId,
            Long attemptId);

    AssessmentResultResponse getResult(AuthenticatedUser currentUser, Long assessmentId);

    AssessmentResultResponse getResultByAttempt(AuthenticatedUser currentUser, Long attemptId);
}
