package com.example.lms.academic.assessment.mapper;

import com.example.lms.academic.assessment.dto.AssessmentOptionResponse;
import com.example.lms.academic.assessment.dto.AssessmentQuestionResponse;
import com.example.lms.academic.assessment.dto.AssessmentSummaryResponse;
import com.example.lms.academic.assessment.dto.StudentAssessmentDetailResponse;
import com.example.lms.academic.assessment.dto.StudentAssessmentSummaryResponse;
import com.example.lms.academic.assessment.dto.TeacherAssessmentDetailResponse;
import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentQuestion;
import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class AssessmentMapper {

    public AssessmentSummaryResponse toSummaryResponse(Assessment assessment, long questionCount) {
        return new AssessmentSummaryResponse(
                assessment.getId(),
                assessment.getCourse().getId(),
                assessment.getCourse().getTitle(),
                assessment.getBatch().getId(),
                assessment.getBatch().getName(),
                assessment.getCreatedByUser().getId(),
                fullName(assessment.getCreatedByUser().getFirstName(), assessment.getCreatedByUser().getLastName()),
                assessment.getTitle(),
                assessment.getDescription(),
                assessment.getType(),
                assessment.getTotalMarks(),
                assessment.getPassMarks(),
                assessment.getDurationMinutes(),
                assessment.getStartAt(),
                assessment.getEndAt(),
                assessment.getMaxAttempts(),
                assessment.isAllowLateSubmission(),
                assessment.isShuffleQuestions(),
                assessment.isShuffleOptions(),
                assessment.getResultPublishMode(),
                assessment.getStatus(),
                questionCount,
                assessment.getCreatedAt(),
                assessment.getUpdatedAt()
        );
    }

    public TeacherAssessmentDetailResponse toTeacherDetailResponse(Assessment assessment, List<AssessmentQuestion> questions) {
        long objectiveCount = questions.stream()
                .filter(question -> switch (question.getQuestionType()) {
                    case SINGLE_CHOICE, MULTIPLE_CHOICE, TRUE_FALSE -> true;
                    case SHORT_ANSWER, LONG_ANSWER -> false;
                })
                .count();
        long subjectiveCount = questions.size() - objectiveCount;

        return new TeacherAssessmentDetailResponse(
                assessment.getId(),
                assessment.getInstitute().getId(),
                assessment.getCourse().getId(),
                assessment.getCourse().getTitle(),
                assessment.getBatch().getId(),
                assessment.getBatch().getName(),
                assessment.getCreatedByUser().getId(),
                fullName(assessment.getCreatedByUser().getFirstName(), assessment.getCreatedByUser().getLastName()),
                assessment.getTitle(),
                assessment.getDescription(),
                assessment.getInstructions(),
                assessment.getType(),
                assessment.getTotalMarks(),
                assessment.getPassMarks(),
                assessment.getDurationMinutes(),
                assessment.getStartAt(),
                assessment.getEndAt(),
                assessment.getMaxAttempts(),
                assessment.isAllowLateSubmission(),
                assessment.isShuffleQuestions(),
                assessment.isShuffleOptions(),
                assessment.getResultPublishMode(),
                assessment.getStatus(),
                questions.size(),
                objectiveCount,
                subjectiveCount,
                questions.stream().map(question -> toQuestionResponse(question, true)).toList(),
                assessment.getCreatedAt(),
                assessment.getUpdatedAt()
        );
    }

    public StudentAssessmentSummaryResponse toStudentSummaryResponse(
            Assessment assessment,
            long questionCount,
            long remainingAttempts,
            boolean canAttempt,
            Long latestAttemptId,
            AssessmentAttemptStatus latestAttemptStatus,
            boolean resultPublished) {
        return new StudentAssessmentSummaryResponse(
                assessment.getId(),
                assessment.getCourse().getId(),
                assessment.getCourse().getTitle(),
                assessment.getBatch().getId(),
                assessment.getBatch().getName(),
                assessment.getTitle(),
                assessment.getDescription(),
                assessment.getType(),
                assessment.getTotalMarks(),
                assessment.getPassMarks(),
                assessment.getDurationMinutes(),
                assessment.getStartAt(),
                assessment.getEndAt(),
                assessment.getMaxAttempts(),
                assessment.isAllowLateSubmission(),
                assessment.isShuffleQuestions(),
                assessment.isShuffleOptions(),
                assessment.getResultPublishMode(),
                assessment.getStatus(),
                questionCount,
                remainingAttempts,
                canAttempt,
                latestAttemptId,
                latestAttemptStatus,
                resultPublished
        );
    }

    public StudentAssessmentDetailResponse toStudentDetailResponse(
            Assessment assessment,
            List<AssessmentQuestion> questions,
            long remainingAttempts,
            boolean canAttempt,
            Long latestAttemptId,
            AssessmentAttemptStatus latestAttemptStatus,
            Instant currentServerTime) {
        long objectiveCount = questions.stream()
                .filter(question -> switch (question.getQuestionType()) {
                    case SINGLE_CHOICE, MULTIPLE_CHOICE, TRUE_FALSE -> true;
                    case SHORT_ANSWER, LONG_ANSWER -> false;
                })
                .count();
        long subjectiveCount = questions.size() - objectiveCount;

        return new StudentAssessmentDetailResponse(
                assessment.getId(),
                assessment.getCourse().getId(),
                assessment.getCourse().getTitle(),
                assessment.getBatch().getId(),
                assessment.getBatch().getName(),
                assessment.getTitle(),
                assessment.getDescription(),
                assessment.getInstructions(),
                assessment.getType(),
                assessment.getTotalMarks(),
                assessment.getPassMarks(),
                assessment.getDurationMinutes(),
                assessment.getStartAt(),
                assessment.getEndAt(),
                assessment.getMaxAttempts(),
                assessment.isAllowLateSubmission(),
                assessment.isShuffleQuestions(),
                assessment.isShuffleOptions(),
                assessment.getResultPublishMode(),
                assessment.getStatus(),
                questions.size(),
                objectiveCount,
                subjectiveCount,
                remainingAttempts,
                canAttempt,
                latestAttemptId,
                latestAttemptStatus,
                currentServerTime
        );
    }

    public AssessmentQuestionResponse toQuestionResponse(AssessmentQuestion question, boolean revealCorrectAnswers) {
        return new AssessmentQuestionResponse(
                question.getId(),
                question.getQuestionText(),
                question.getQuestionType(),
                question.getMarks(),
                question.getNegativeMarks(),
                question.getSortOrder(),
                question.isRequiredFlag(),
                revealCorrectAnswers ? question.getAnswerKeyText() : null,
                revealCorrectAnswers ? question.getExplanation() : null,
                question.getOptions().stream()
                        .map(option -> new AssessmentOptionResponse(
                                option.getId(),
                                option.getOptionText(),
                                revealCorrectAnswers ? option.isCorrect() : null,
                                option.getSortOrder()))
                        .toList()
        );
    }

    private String fullName(String firstName, String lastName) {
        return (firstName + " " + lastName).trim();
    }
}
