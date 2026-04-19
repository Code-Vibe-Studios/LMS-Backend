package com.example.lms.academic.assessment.dto;

public record AssessmentOptionResponse(
        Long id,
        String optionText,
        Boolean isCorrect,
        Integer sortOrder
) {
}
