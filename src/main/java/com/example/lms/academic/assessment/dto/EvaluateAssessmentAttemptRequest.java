package com.example.lms.academic.assessment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record EvaluateAssessmentAttemptRequest(
        @Valid
        @NotEmpty(message = "At least one evaluation item is required")
        List<SubjectiveAnswerEvaluationRequest> answers
) {
}
