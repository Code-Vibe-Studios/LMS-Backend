package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.assessment.enums.AssessmentEvaluationStatus;
import com.example.lms.academic.assessment.enums.AssessmentResultStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record AssessmentSubmissionSummaryResponse(
        Long attemptId,
        Long studentId,
        String studentName,
        Integer attemptNumber,
        AssessmentAttemptStatus attemptStatus,
        Instant startedAt,
        Instant submittedAt,
        boolean autoSubmitted,
        Long timeSpentSeconds,
        BigDecimal obtainedMarks,
        BigDecimal percentage,
        AssessmentResultStatus resultStatus,
        AssessmentEvaluationStatus evaluationStatus,
        boolean resultPublished
) {
}
