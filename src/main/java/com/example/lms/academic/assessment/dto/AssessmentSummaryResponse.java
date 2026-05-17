package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.enums.AssessmentType;
import com.example.lms.academic.assessment.enums.ResultPublishMode;
import java.math.BigDecimal;
import java.time.Instant;

public record AssessmentSummaryResponse(
        Long id,
        Long courseId,
        String courseTitle,
        Long batchId,
        String batchName,
        Long createdByUserId,
        String createdByName,
        String title,
        String description,
        AssessmentType type,
        BigDecimal totalMarks,
        BigDecimal passMarks,
        Integer durationMinutes,
        Instant startAt,
        Instant endAt,
        Integer maxAttempts,
        boolean allowLateSubmission,
        boolean shuffleQuestions,
        boolean shuffleOptions,
        ResultPublishMode resultPublishMode,
        AssessmentStatus status,
        long questionCount,
        Instant createdAt,
        Instant updatedAt
) {
}
