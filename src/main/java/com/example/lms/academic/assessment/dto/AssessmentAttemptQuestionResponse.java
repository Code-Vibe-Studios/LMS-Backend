package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentAnswerCorrectnessStatus;
import com.example.lms.academic.assessment.enums.AssessmentQuestionType;
import java.math.BigDecimal;
import java.util.List;

public record AssessmentAttemptQuestionResponse(
        Long answerId,
        Long questionId,
        String questionText,
        AssessmentQuestionType questionType,
        BigDecimal marks,
        BigDecimal negativeMarks,
        Integer sortOrder,
        boolean requiredFlag,
        List<AssessmentOptionResponse> options,
        List<Long> selectedOptionIds,
        String answerText,
        String subjectiveAnswerText,
        BigDecimal awardedMarks,
        AssessmentAnswerCorrectnessStatus correctnessStatus,
        String evaluatorFeedback
) {
}
