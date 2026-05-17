package com.example.lms.academic.assessment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record EvaluationRequest(
        @Valid
        @NotEmpty(message = "At least one answer evaluation is required")
        List<EvaluationAnswerRequest> answers
) {
}
