package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentEvaluationStatus;
import com.example.lms.academic.assessment.enums.AssessmentResultStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AssessmentResultResponse(
        Long assessmentId,
        String assessmentTitle,
        Long attemptId,
        Integer attemptNumber,
        BigDecimal totalMarks,
        BigDecimal obtainedMarks,
        BigDecimal percentage,
        AssessmentResultStatus resultStatus,
        AssessmentEvaluationStatus evaluationStatus,
        Instant publishedAt,
        String teacherFeedbackSummary,
        List<AssessmentResultQuestionResponse> questionResults
) {
}
