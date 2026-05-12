package com.example.lms.academic.assessment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record SubjectiveAnswerEvaluationRequest(
        @NotNull(message = "Answer id is required")
        Long answerId,
        @NotNull(message = "Awarded marks are required")
        @DecimalMin(value = "0.00", message = "Awarded marks must be zero or greater")
        BigDecimal awardedMarks,
        @Size(max = 5000, message = "Evaluator feedback must not exceed 5000 characters")
        String evaluatorFeedback
) {
}
