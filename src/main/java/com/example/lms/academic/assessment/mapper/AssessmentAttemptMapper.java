package com.example.lms.academic.assessment.mapper;

import com.example.lms.academic.assessment.dto.AssessmentAttemptDetailResponse;
import com.example.lms.academic.assessment.dto.AssessmentAttemptQuestionResponse;
import com.example.lms.academic.assessment.dto.AssessmentOptionResponse;
import com.example.lms.academic.assessment.dto.AssessmentSubmissionDetailResponse;
import com.example.lms.academic.assessment.dto.AssessmentSubmissionSummaryResponse;
import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.entity.AssessmentQuestion;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import com.example.lms.academic.assessment.service.AssessmentTimeCalculator;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class AssessmentAttemptMapper {

    private final AssessmentTimeCalculator timeCalculator;

    public AssessmentAttemptMapper(AssessmentTimeCalculator timeCalculator) {
        this.timeCalculator = timeCalculator;
    }

    public AssessmentSubmissionSummaryResponse toSubmissionSummaryResponse(
            AssessmentAttempt attempt,
            AssessmentResult result) {
        return new AssessmentSubmissionSummaryResponse(
                attempt.getId(),
                attempt.getStudent().getId(),
                fullName(attempt.getStudent().getFirstName(), attempt.getStudent().getLastName()),
                attempt.getAttemptNumber(),
                attempt.getStatus(),
                attempt.getStartedAt(),
                attempt.getSubmittedAt(),
                attempt.isAutoSubmitted(),
                attempt.getTimeSpentSeconds(),
                result != null ? result.getObtainedMarks() : null,
                result != null ? result.getPercentage() : null,
                result != null ? result.getResultStatus() : null,
                result != null ? result.getEvaluationStatus() : null,
                result != null && (result.getPublishedAt() != null || result.isPublished())
        );
    }

    public AssessmentSubmissionDetailResponse toSubmissionDetailResponse(
            AssessmentAttempt attempt,
            List<AssessmentQuestion> questions,
            List<AssessmentAnswer> answers,
            AssessmentResult result) {
        Map<Long, AssessmentAnswer> answerByQuestionId = answers.stream()
                .collect(Collectors.toMap(answer -> answer.getQuestion().getId(), Function.identity()));
        Assessment assessment = attempt.getAssessment();

        return new AssessmentSubmissionDetailResponse(
                attempt.getId(),
                assessment.getId(),
                assessment.getTitle(),
                attempt.getStudent().getId(),
                fullName(attempt.getStudent().getFirstName(), attempt.getStudent().getLastName()),
                attempt.getAttemptNumber(),
                attempt.getStatus(),
                attempt.getStartedAt(),
                attempt.getSubmittedAt(),
                attempt.isAutoSubmitted(),
                attempt.getTimeSpentSeconds(),
                timeCalculator.calculateDueAt(assessment, attempt),
                assessment.getTotalMarks(),
                result != null ? result.getObtainedMarks() : null,
                result != null ? result.getPercentage() : null,
                result != null ? result.getResultStatus() : null,
                result != null ? result.getEvaluationStatus() : null,
                result != null ? result.getPublishedAt() : null,
                result != null && result.getEvaluatedBy() != null ? result.getEvaluatedBy().getId() : null,
                result != null && result.getEvaluatedBy() != null
                        ? fullName(result.getEvaluatedBy().getFirstName(), result.getEvaluatedBy().getLastName())
                        : null,
                questions.stream()
                        .map(question -> toQuestionResponse(question, answerByQuestionId.get(question.getId()), true))
                        .toList()
        );
    }

    public AssessmentAttemptDetailResponse toAttemptDetailResponse(
            AssessmentAttempt attempt,
            List<AssessmentQuestion> questions,
            List<AssessmentAnswer> answers,
            AssessmentResult result,
            Instant currentTime,
            boolean revealEvaluation) {
        Map<Long, AssessmentAnswer> answerByQuestionId = answers.stream()
                .collect(Collectors.toMap(answer -> answer.getQuestion().getId(), Function.identity()));
        Assessment assessment = attempt.getAssessment();

        return new AssessmentAttemptDetailResponse(
                attempt.getId(),
                assessment.getId(),
                assessment.getTitle(),
                attempt.getAttemptNumber(),
                attempt.getStatus(),
                attempt.getStartedAt(),
                attempt.getSubmittedAt(),
                attempt.isAutoSubmitted(),
                attempt.getTimeSpentSeconds(),
                timeCalculator.calculateDueAt(assessment, attempt),
                attempt.getStatus() == com.example.lms.academic.assessment.enums.AssessmentAttemptStatus.IN_PROGRESS
                        ? timeCalculator.remainingSeconds(assessment, attempt, currentTime)
                        : 0L,
                assessment.getTotalMarks(),
                assessment.getPassMarks(),
                revealEvaluation && result != null ? result.getObtainedMarks() : null,
                revealEvaluation && result != null ? result.getPercentage() : null,
                revealEvaluation && result != null ? result.getResultStatus() : null,
                result != null ? result.getEvaluationStatus() : null,
                revealEvaluation && result != null ? result.getPublishedAt() : null,
                questions.stream()
                        .map(question -> toQuestionResponse(question, answerByQuestionId.get(question.getId()), revealEvaluation))
                        .toList()
        );
    }

    private AssessmentAttemptQuestionResponse toQuestionResponse(
            AssessmentQuestion question,
            AssessmentAnswer answer,
            boolean revealEvaluation) {
        List<Long> selectedOptionIds = answer == null
                ? List.of()
                : answer.getSelectedOptions().stream()
                .map(selectedOption -> selectedOption.getOption().getId())
                .toList();

        return new AssessmentAttemptQuestionResponse(
                answer != null ? answer.getId() : null,
                question.getId(),
                question.getQuestionText(),
                question.getQuestionType(),
                question.getMarks(),
                question.getNegativeMarks(),
                question.getSortOrder(),
                question.isRequiredFlag(),
                question.getOptions().stream()
                        .map(option -> new AssessmentOptionResponse(
                                option.getId(),
                                option.getOptionText(),
                                revealEvaluation ? option.isCorrect() : null,
                                option.getSortOrder()))
                        .toList(),
                selectedOptionIds,
                answer != null ? answer.getAnswerText() : null,
                answer != null ? answer.getSubjectiveAnswerText() : null,
                revealEvaluation && answer != null ? answer.getAwardedMarks() : null,
                revealEvaluation && answer != null ? answer.getCorrectnessStatus() : null,
                revealEvaluation && answer != null ? answer.getEvaluatorFeedback() : null
        );
    }

    private String fullName(String firstName, String lastName) {
        return (firstName + " " + lastName).trim();
    }
}
