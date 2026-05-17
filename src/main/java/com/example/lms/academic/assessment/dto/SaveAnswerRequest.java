package com.example.lms.academic.assessment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SaveAnswerRequest(
        @NotNull(message = "Question id is required")
        Long questionId,
        @Size(max = 10000, message = "Answer text must not exceed 10000 characters")
        String answerText,
        @Size(max = 20000, message = "Subjective answer text must not exceed 20000 characters")
        String textAnswer,
        List<Long> selectedOptionIds
) {
}
