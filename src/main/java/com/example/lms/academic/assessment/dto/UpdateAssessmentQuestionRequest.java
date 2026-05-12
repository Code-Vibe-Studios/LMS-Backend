package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentQuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record UpdateAssessmentQuestionRequest(
        @NotBlank(message = "Question text is required")
        @Size(max = 10000, message = "Question text must not exceed 10000 characters")
        String questionText,
        @NotNull(message = "Question type is required")
        AssessmentQuestionType questionType,
        @NotNull(message = "Marks are required")
        @DecimalMin(value = "0.01", message = "Marks must be greater than zero")
        BigDecimal marks,
        @DecimalMin(value = "0.00", message = "Negative marks must be zero or greater")
        BigDecimal negativeMarks,
        @NotNull(message = "Sort order is required")
        @Min(value = 1, message = "Sort order must be at least 1")
        Integer sortOrder,
        Boolean requiredFlag,
        @Size(max = 10000, message = "Answer key must not exceed 10000 characters")
        String answerKeyText,
        @Size(max = 10000, message = "Explanation must not exceed 10000 characters")
        String explanation,
        @Valid
        List<AssessmentOptionRequest> options
) {
}
