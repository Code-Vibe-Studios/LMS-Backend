package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.assessment.enums.AssessmentEvaluationStatus;
import com.example.lms.academic.assessment.enums.AssessmentResultStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AssessmentSubmissionDetailResponse(
        Long attemptId,
        Long assessmentId,
        String assessmentTitle,
        Long studentId,
        String studentName,
        Integer attemptNumber,
        AssessmentAttemptStatus attemptStatus,
        Instant startedAt,
        Instant submittedAt,
        boolean autoSubmitted,
        Long timeSpentSeconds,
        Instant dueAt,
        BigDecimal totalMarks,
        BigDecimal obtainedMarks,
        BigDecimal percentage,
        AssessmentResultStatus resultStatus,
        AssessmentEvaluationStatus evaluationStatus,
        Instant publishedAt,
        Long evaluatedByUserId,
        String evaluatedByName,
        List<AssessmentAttemptQuestionResponse> questions
) {
}
