package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentAnswerCorrectnessStatus;
import com.example.lms.academic.assessment.enums.AssessmentQuestionType;
import java.math.BigDecimal;

public record AssessmentResultQuestionResponse(
        Long questionId,
        String questionText,
        AssessmentQuestionType questionType,
        BigDecimal totalMarks,
        BigDecimal awardedMarks,
        AssessmentAnswerCorrectnessStatus correctnessStatus,
        String evaluatorFeedback
) {
}
