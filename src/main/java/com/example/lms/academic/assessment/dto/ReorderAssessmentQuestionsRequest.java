package com.example.lms.academic.assessment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record ReorderAssessmentQuestionsRequest(
        @Valid
        @NotEmpty(message = "At least one question reorder item is required")
        List<QuestionOrderItem> questions
) {

    public record QuestionOrderItem(
            Long questionId,
            Integer sortOrder
    ) {
    }
}
