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
        long assignedStudentCount,
        long attemptedCount,
        long submittedCount,
        long pendingEvaluationCount,
        long evaluatedCount,
        BigDecimal averageScore,
        BigDecimal highestScore,
        BigDecimal lowestScore,
        long passCount,
        long failCount,
        BigDecimal passPercentage,
        Instant startAt,
        Instant endAt
) {
}
