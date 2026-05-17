package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentQuestionType;
import java.math.BigDecimal;
import java.util.List;

public record QuestionResponse(
        Long id,
        String questionText,
        AssessmentQuestionType questionType,
        BigDecimal marks,
        BigDecimal negativeMarks,
        String explanation,
        boolean required,
        Integer displayOrder,
        List<AssessmentOptionResponse> options
) {
}
