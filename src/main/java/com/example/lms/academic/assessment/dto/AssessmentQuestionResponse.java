package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentQuestionType;
import java.math.BigDecimal;
import java.util.List;

public record AssessmentQuestionResponse(
        Long id,
        String questionText,
        AssessmentQuestionType questionType,
        BigDecimal marks,
        BigDecimal negativeMarks,
        Integer sortOrder,
        boolean requiredFlag,
        String answerKeyText,
        String explanation,
        List<AssessmentOptionResponse> options
) {
}
