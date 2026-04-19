package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.entity.AssessmentOption;
import com.example.lms.academic.assessment.enums.AssessmentAnswerCorrectnessStatus;
import com.example.lms.academic.assessment.enums.AssessmentQuestionType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AssessmentAutoEvaluationServiceImpl implements AssessmentAutoEvaluationService {

    @Override
    public void evaluateAnswers(AssessmentAttempt attempt, java.util.List<AssessmentAnswer> answers) {
        for (AssessmentAnswer answer : answers) {
            switch (answer.getQuestion().getQuestionType()) {
                case SINGLE_CHOICE, TRUE_FALSE -> evaluateSingleSelection(answer);
                case MULTIPLE_CHOICE -> evaluateMultipleSelection(answer);
                case SHORT_ANSWER, LONG_ANSWER -> markPending(answer);
            }
        }
    }

    private void evaluateSingleSelection(AssessmentAnswer answer) {
        Set<Long> selectedOptionIds = selectedOptionIds(answer);
        Set<Long> correctOptionIds = correctOptionIds(answer);

        if (selectedOptionIds.isEmpty()) {
            answer.setAwardedMarks(BigDecimal.ZERO);
            answer.setCorrectnessStatus(AssessmentAnswerCorrectnessStatus.INCORRECT);
            return;
        }

        if (selectedOptionIds.equals(correctOptionIds)) {
            answer.setAwardedMarks(answer.getQuestion().getMarks());
            answer.setCorrectnessStatus(AssessmentAnswerCorrectnessStatus.CORRECT);
            return;
        }

        answer.setAwardedMarks(applyNegativeMarks(answer, true));
        answer.setCorrectnessStatus(AssessmentAnswerCorrectnessStatus.INCORRECT);
    }

    private void evaluateMultipleSelection(AssessmentAnswer answer) {
        Set<Long> selectedOptionIds = selectedOptionIds(answer);
        Set<Long> correctOptionIds = correctOptionIds(answer);

        if (selectedOptionIds.isEmpty()) {
            answer.setAwardedMarks(BigDecimal.ZERO);
            answer.setCorrectnessStatus(AssessmentAnswerCorrectnessStatus.INCORRECT);
            return;
        }

        if (selectedOptionIds.equals(correctOptionIds)) {
            answer.setAwardedMarks(answer.getQuestion().getMarks());
            answer.setCorrectnessStatus(AssessmentAnswerCorrectnessStatus.CORRECT);
            return;
        }

        if (correctOptionIds.containsAll(selectedOptionIds)) {
            BigDecimal partialMarks = answer.getQuestion().getMarks()
                    .multiply(BigDecimal.valueOf(selectedOptionIds.size()))
                    .divide(BigDecimal.valueOf(correctOptionIds.size()), 2, RoundingMode.HALF_UP);
            answer.setAwardedMarks(partialMarks);
            answer.setCorrectnessStatus(partialMarks.compareTo(BigDecimal.ZERO) > 0
                    ? AssessmentAnswerCorrectnessStatus.PARTIAL
                    : AssessmentAnswerCorrectnessStatus.INCORRECT);
            return;
        }

        answer.setAwardedMarks(applyNegativeMarks(answer, true));
        answer.setCorrectnessStatus(AssessmentAnswerCorrectnessStatus.INCORRECT);
    }

    private void markPending(AssessmentAnswer answer) {
        answer.setAwardedMarks(null);
        answer.setCorrectnessStatus(AssessmentAnswerCorrectnessStatus.PENDING);
    }

    private BigDecimal applyNegativeMarks(AssessmentAnswer answer, boolean answered) {
        if (!answered || answer.getQuestion().getNegativeMarks() == null
                || answer.getQuestion().getNegativeMarks().compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return answer.getQuestion().getNegativeMarks().negate();
    }

    private Set<Long> selectedOptionIds(AssessmentAnswer answer) {
        return answer.getSelectedOptions().stream()
                .map(selectedOption -> selectedOption.getOption().getId())
                .collect(Collectors.toSet());
    }

    private Set<Long> correctOptionIds(AssessmentAnswer answer) {
        return answer.getQuestion().getOptions().stream()
                .filter(AssessmentOption::isCorrect)
                .map(AssessmentOption::getId)
                .collect(Collectors.toSet());
    }
}
