package com.example.lms.academic.assessment.mapper;

import com.example.lms.academic.assessment.dto.AssessmentResultQuestionResponse;
import com.example.lms.academic.assessment.dto.AssessmentResultResponse;
import com.example.lms.academic.assessment.dto.InstituteAssessmentOverviewItemResponse;
import com.example.lms.academic.assessment.dto.InstituteAssessmentResultItemResponse;
import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class AssessmentResultMapper {

    public AssessmentResultResponse toStudentResultResponse(
            Assessment assessment,
            AssessmentResult result,
            List<AssessmentAnswer> answers) {
        String feedbackSummary = answers.stream()
                .map(AssessmentAnswer::getEvaluatorFeedback)
                .filter(feedback -> feedback != null && !feedback.isBlank())
                .findFirst()
                .orElse(null);
        if (feedbackSummary == null && result != null && result.getOverallFeedback() != null && !result.getOverallFeedback().isBlank()) {
            feedbackSummary = result.getOverallFeedback().trim();
        }

        return new AssessmentResultResponse(
                assessment.getId(),
                assessment.getTitle(),
                result.getAttempt().getId(),
                result.getAttempt().getAttemptNumber(),
                result.getTotalMarks(),
                result.getObtainedMarks(),
                result.getPercentage(),
                result.getResultStatus(),
                result.getEvaluationStatus(),
                result.getPublishedAt(),
                feedbackSummary,
                answers.stream()
                        .map(answer -> new AssessmentResultQuestionResponse(
                                answer.getQuestion().getId(),
                                answer.getQuestion().getQuestionText(),
                                answer.getQuestion().getQuestionType(),
                                answer.getQuestion().getMarks(),
                                answer.getAwardedMarks(),
                                answer.getCorrectnessStatus(),
                                answer.getEvaluatorFeedback()))
                        .toList()
        );
    }

    public InstituteAssessmentOverviewItemResponse toOverviewItemResponse(
            Assessment assessment,
            long questionCount,
            long submissionCount,
            long evaluatedCount,
            long pendingEvaluationCount,
            long passCount,
            long failCount) {
        return new InstituteAssessmentOverviewItemResponse(
                assessment.getId(),
                assessment.getTitle(),
                assessment.getType(),
                assessment.getStatus(),
                assessment.getCourse().getId(),
                assessment.getCourse().getTitle(),
                assessment.getBatch().getId(),
                assessment.getBatch().getName(),
                assessment.getCreatedByUser().getId(),
                fullName(assessment.getCreatedByUser().getFirstName(), assessment.getCreatedByUser().getLastName()),
                questionCount,
                submissionCount,
                evaluatedCount,
                pendingEvaluationCount,
                passCount,
                failCount,
                assessment.getStartAt(),
                assessment.getEndAt(),
                assessment.getCreatedAt()
        );
    }

    public InstituteAssessmentResultItemResponse toInstituteResultItemResponse(AssessmentResult result) {
        return new InstituteAssessmentResultItemResponse(
                result.getId(),
                result.getAssessment().getId(),
                result.getAssessment().getTitle(),
                result.getAssessment().getStatus(),
                result.getAssessment().getCourse().getId(),
                result.getAssessment().getCourse().getTitle(),
                result.getAssessment().getBatch().getId(),
                result.getAssessment().getBatch().getName(),
                result.getAssessment().getCreatedByUser().getId(),
                fullName(
                        result.getAssessment().getCreatedByUser().getFirstName(),
                        result.getAssessment().getCreatedByUser().getLastName()),
                result.getAttempt().getId(),
                result.getAttempt().getAttemptNumber(),
                result.getAttempt().getStatus(),
                result.getStudent().getId(),
                fullName(result.getStudent().getFirstName(), result.getStudent().getLastName()),
                result.getObtainedMarks(),
                result.getPercentage(),
                result.getResultStatus(),
                result.getEvaluationStatus(),
                result.getAttempt().getSubmittedAt(),
                result.getPublishedAt()
        );
    }

    private String fullName(String firstName, String lastName) {
        return (firstName + " " + lastName).trim();
    }
}
