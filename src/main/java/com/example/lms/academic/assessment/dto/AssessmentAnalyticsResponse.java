package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.enums.AssessmentType;
import java.math.BigDecimal;
import java.time.Instant;

public record AssessmentAnalyticsResponse(
        Long assessmentId,
        String assessmentTitle,
        AssessmentType assessmentType,
        AssessmentStatus assessmentStatus,
        Long courseId,
        String courseTitle,
        Long batchId,
        String batchName,
        Long teacherId,
        String teacherName,
        long questionCount,
        long totalAttempts,
        long inProgressCount,
        long submittedCount,
        long autoSubmittedCount,
        long uniqueStudentsAttempted,
        long evaluatedCount,
        long pendingEvaluationCount,
        long publishedResultCount,
        long passCount,
        long failCount,
        BigDecimal averageScore,
        BigDecimal highestScore,
        BigDecimal lowestScore,
        Instant startAt,
        Instant endAt
) {
}
