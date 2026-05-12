package com.example.lms.academic.assessment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record SaveAssessmentAnswersRequest(
        @NotNull(message = "Attempt id is required")
        Long attemptId,
        @Valid
        @NotEmpty(message = "At least one answer is required")
        List<StudentQuestionAnswerRequest> answers
) {
}
