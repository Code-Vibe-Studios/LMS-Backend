package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.enums.AssessmentType;
import com.example.lms.academic.assessment.enums.ResultPublishMode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AssessmentResponse(
        Long id,
        Long instituteId,
        Long courseId,
        String courseName,
        Long batchId,
        String batchName,
        Long createdByUserId,
        String createdByName,
        String title,
        String description,
        AssessmentType assessmentType,
        BigDecimal totalMarks,
        BigDecimal passMarks,
        Integer durationMinutes,
        Instant startAt,
        Instant endAt,
        Integer maxAttempts,
        boolean shuffleQuestions,
        boolean shuffleOptions,
        boolean allowLateSubmission,
        ResultPublishMode resultPublishMode,
        AssessmentStatus status,
        List<QuestionResponse> questions,
        Instant createdAt,
        Instant updatedAt
) {
}
