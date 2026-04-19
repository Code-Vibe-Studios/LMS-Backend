package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.dto.AssessmentAnalyticsResponse;
import com.example.lms.academic.assessment.dto.InstituteAssessmentOverviewItemResponse;
import com.example.lms.academic.assessment.dto.InstituteAssessmentResultItemResponse;
import com.example.lms.academic.assessment.dto.PageResponse;
import com.example.lms.academic.assessment.enums.AssessmentEvaluationStatus;
import com.example.lms.academic.assessment.enums.AssessmentResultStatus;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.security.service.AuthenticatedUser;

public interface AssessmentInstituteAdminService {

    PageResponse<InstituteAssessmentOverviewItemResponse> getOverview(
            AuthenticatedUser currentUser,
            Long courseId,
            Long batchId,
            Long teacherId,
            AssessmentStatus status,
            String title,
            int page,
            int size);

    PageResponse<InstituteAssessmentResultItemResponse> getResults(
            AuthenticatedUser currentUser,
            Long courseId,
            Long batchId,
            Long teacherId,
            AssessmentStatus status,
            AssessmentResultStatus resultStatus,
            AssessmentEvaluationStatus evaluationStatus,
            int page,
            int size);

    AssessmentAnalyticsResponse getAnalytics(AuthenticatedUser currentUser, Long assessmentId);
}
