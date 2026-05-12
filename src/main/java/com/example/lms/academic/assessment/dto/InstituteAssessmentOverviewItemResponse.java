package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.enums.AssessmentType;
import java.time.Instant;

public record InstituteAssessmentOverviewItemResponse(
        Long assessmentId,
        String title,
        AssessmentType type,
        AssessmentStatus status,
        Long courseId,
        String courseTitle,
        Long batchId,
        String batchName,
        Long teacherId,
        String teacherName,
        long questionCount,
        long submissionCount,
        long evaluatedCount,
        long pendingEvaluationCount,
        long passCount,
        long failCount,
        Instant startAt,
        Instant endAt,
        Instant createdAt
) {
}
