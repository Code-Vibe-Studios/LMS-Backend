package com.example.lms.academic.assessment.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AssessmentOptionRequest(
        @NotBlank(message = "Option text is required")
        @Size(max = 2000, message = "Option text must not exceed 2000 characters")
        String optionText,
        @NotNull(message = "Correct flag is required")
        Boolean isCorrect,
        @NotNull(message = "Sort order is required")
        @Min(value = 1, message = "Sort order must be at least 1")
        Integer sortOrder
) {
}
