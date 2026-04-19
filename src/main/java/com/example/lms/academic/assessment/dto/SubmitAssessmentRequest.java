package com.example.lms.academic.assessment.dto;

import jakarta.validation.constraints.NotNull;

public record SubmitAssessmentRequest(
        @NotNull(message = "Attempt id is required")
        Long attemptId
) {
}
