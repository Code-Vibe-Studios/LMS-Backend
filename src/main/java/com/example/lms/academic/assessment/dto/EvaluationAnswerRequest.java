package com.example.lms.academic.assessment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record EvaluationAnswerRequest(
        @NotNull(message = "Answer id is required")
        Long answerId,
        @NotNull(message = "Marks awarded is required")
        @DecimalMin(value = "0.00", message = "Marks awarded must be zero or greater")
        BigDecimal marksAwarded,
        @Size(max = 5000, message = "Teacher feedback must not exceed 5000 characters")
        String teacherFeedback
) {
}
