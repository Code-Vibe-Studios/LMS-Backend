package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.dto.EvaluateAssessmentAttemptRequest;
import com.example.lms.academic.assessment.dto.SubjectiveAnswerEvaluationRequest;
import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.enums.AssessmentAnswerCorrectnessStatus;
import com.example.lms.academic.assessment.enums.AssessmentQuestionType;
import com.example.lms.common.exception.ValidationException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class AssessmentManualEvaluationServiceImpl implements AssessmentManualEvaluationService {

    @Override
    public void applyEvaluations(
            AssessmentAttempt attempt,
            List<AssessmentAnswer> answers,
            EvaluateAssessmentAttemptRequest request) {
        Map<Long, AssessmentAnswer> answerById = new HashMap<>();
        answers.forEach(answer -> answerById.put(answer.getId(), answer));

        Set<Long> processedAnswerIds = new HashSet<>();
        for (SubjectiveAnswerEvaluationRequest evaluationRequest : request.answers()) {
            if (!processedAnswerIds.add(evaluationRequest.answerId())) {
                throw new ValidationException("Duplicate answer evaluations are not allowed");
            }

            AssessmentAnswer answer = answerById.get(evaluationRequest.answerId());
            if (answer == null) {
                throw new ValidationException("Answer does not belong to the specified attempt");
            }
            if (answer.getQuestion().getQuestionType() != AssessmentQuestionType.SHORT_ANSWER
                    && answer.getQuestion().getQuestionType() != AssessmentQuestionType.LONG_ANSWER) {
                throw new ValidationException("Only subjective answers can be manually evaluated");
            }
            if (evaluationRequest.awardedMarks().compareTo(answer.getQuestion().getMarks()) > 0) {
                throw new ValidationException("Awarded marks cannot exceed question marks");
            }

            answer.setAwardedMarks(evaluationRequest.awardedMarks());
            answer.setEvaluatorFeedback(StringUtils.hasText(evaluationRequest.evaluatorFeedback())
                    ? evaluationRequest.evaluatorFeedback().trim()
                    : null);
            answer.setCorrectnessStatus(resolveCorrectness(answer.getQuestion().getMarks(), evaluationRequest.awardedMarks()));
        }
    }

    private AssessmentAnswerCorrectnessStatus resolveCorrectness(BigDecimal totalMarks, BigDecimal awardedMarks) {
        if (awardedMarks.compareTo(BigDecimal.ZERO) <= 0) {
            return AssessmentAnswerCorrectnessStatus.INCORRECT;
        }
        if (awardedMarks.compareTo(totalMarks) >= 0) {
            return AssessmentAnswerCorrectnessStatus.CORRECT;
        }
        return AssessmentAnswerCorrectnessStatus.PARTIAL;
    }
}
