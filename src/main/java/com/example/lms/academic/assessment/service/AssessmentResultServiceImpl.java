package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.dto.AssessmentResultReleaseResponse;
import com.example.lms.academic.assessment.email.AssessmentEmailNotificationService;
import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.assessment.enums.AssessmentEvaluationStatus;
import com.example.lms.academic.assessment.enums.AssessmentQuestionType;
import com.example.lms.academic.assessment.enums.AssessmentResultStatus;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.enums.ResultPublishMode;
import com.example.lms.academic.assessment.repository.AssessmentAttemptRepository;
import com.example.lms.academic.assessment.repository.AssessmentResultRepository;
import com.example.lms.common.exception.BusinessRuleException;
import com.example.lms.user.entity.User;
import com.example.lms.user.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AssessmentResultServiceImpl implements AssessmentResultService {

    private final AssessmentResultRepository assessmentResultRepository;
    private final AssessmentAttemptRepository assessmentAttemptRepository;
    private final UserRepository userRepository;
    private final AssessmentEmailNotificationService assessmentEmailNotificationService;

    public AssessmentResultServiceImpl(
            AssessmentResultRepository assessmentResultRepository,
            AssessmentAttemptRepository assessmentAttemptRepository,
            UserRepository userRepository,
            AssessmentEmailNotificationService assessmentEmailNotificationService) {
        this.assessmentResultRepository = assessmentResultRepository;
        this.assessmentAttemptRepository = assessmentAttemptRepository;
        this.userRepository = userRepository;
        this.assessmentEmailNotificationService = assessmentEmailNotificationService;
    }

    @Override
    public AssessmentResult recalculateResult(
            AssessmentAttempt attempt,
            List<AssessmentAnswer> answers,
            Long evaluatedByUserId) {
        Assessment assessment = attempt.getAssessment();
        AssessmentResult result = assessmentResultRepository.findByAttempt_Id(attempt.getId())
                .orElseGet(() -> AssessmentResult.builder()
                        .assessment(assessment)
                        .attempt(attempt)
                        .student(attempt.getStudent())
                        .published(false)
                        .build());
        boolean previouslyPublished = result.isPublished() || result.getPublishedAt() != null;

        BigDecimal obtainedMarks = answers.stream()
                .map(answer -> answer.getAwardedMarks() == null ? BigDecimal.ZERO : answer.getAwardedMarks())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (obtainedMarks.compareTo(BigDecimal.ZERO) < 0) {
            obtainedMarks = BigDecimal.ZERO;
        }

        long subjectiveQuestionCount = answers.stream()
                .filter(answer -> answer.getQuestion().getQuestionType() == AssessmentQuestionType.SHORT_ANSWER
                        || answer.getQuestion().getQuestionType() == AssessmentQuestionType.LONG_ANSWER)
                .count();
        long evaluatedSubjectiveCount = answers.stream()
                .filter(answer -> (answer.getQuestion().getQuestionType() == AssessmentQuestionType.SHORT_ANSWER
                        || answer.getQuestion().getQuestionType() == AssessmentQuestionType.LONG_ANSWER)
                        && answer.getAwardedMarks() != null)
                .count();

        AssessmentEvaluationStatus evaluationStatus = resolveEvaluationStatus(subjectiveQuestionCount, evaluatedSubjectiveCount);
        BigDecimal percentage = obtainedMarks
                .multiply(BigDecimal.valueOf(100))
                .divide(assessment.getTotalMarks(), 2, RoundingMode.HALF_UP);
        boolean passed = obtainedMarks.compareTo(assessment.getPassMarks()) >= 0;

        result.setTotalMarks(assessment.getTotalMarks());
        result.setObtainedMarks(obtainedMarks);
        result.setPercentage(percentage);
        result.setResultStatus(passed ? AssessmentResultStatus.PASS : AssessmentResultStatus.FAIL);
        result.setEvaluationStatus(evaluationStatus);
        result.setPassed(passed);
        result.setGrade(resolveGrade(percentage));

        if (evaluatedByUserId != null) {
            User evaluator = userRepository.findById(evaluatedByUserId)
                    .orElseThrow(() -> new BusinessRuleException("Evaluator not found"));
            result.setEvaluatedBy(evaluator);
        }

        if (shouldPublishAutomatically(assessment.getResultPublishMode(), evaluationStatus) && !result.isPublished()) {
            applyPublishMetadata(result, null);
        }

        if (evaluationStatus != AssessmentEvaluationStatus.EVALUATED) {
            attempt.setStatus(AssessmentAttemptStatus.MANUAL_EVALUATION_PENDING);
        } else if (result.isPublished()) {
            attempt.setStatus(AssessmentAttemptStatus.RESULT_PUBLISHED);
        } else if (subjectiveQuestionCount > 0) {
            attempt.setStatus(AssessmentAttemptStatus.MANUALLY_EVALUATED);
        } else {
            attempt.setStatus(AssessmentAttemptStatus.AUTO_EVALUATED);
        }

        attempt.setScore(result.getObtainedMarks());
        attempt.setPercentage(result.getPercentage());
        attempt.setPassed(result.getPassed());

        AssessmentResult savedResult = assessmentResultRepository.save(result);
        assessmentAttemptRepository.save(attempt);

        if (!previouslyPublished && savedResult.isPublished()) {
            assessmentEmailNotificationService.notifyResultPublished(savedResult, null, true);
        }
        return savedResult;
    }

    @Override
    public AssessmentResultReleaseResponse releaseResults(Assessment assessment) {
        return bulkPublishResults(assessment, null, true, null);
    }

    @Override
    public AssessmentResult publishResult(
            AssessmentAttempt attempt,
            Long publishedByUserId,
            boolean notifyStudent,
            String customEmailMessage) {
        AssessmentResult result = assessmentResultRepository.findByAttempt_Id(attempt.getId())
                .orElseThrow(() -> new BusinessRuleException("Result not found for attempt"));
        if (result.getEvaluationStatus() != AssessmentEvaluationStatus.EVALUATED) {
            throw new BusinessRuleException("Only fully evaluated results can be published");
        }
        if (!result.isPublished()) {
            applyPublishMetadata(result, publishedByUserId);
        }
        attempt.setStatus(AssessmentAttemptStatus.RESULT_PUBLISHED);
        attempt.setScore(result.getObtainedMarks());
        attempt.setPercentage(result.getPercentage());
        attempt.setPassed(result.getPassed());
        assessmentAttemptRepository.save(attempt);
        AssessmentResult savedResult = assessmentResultRepository.save(result);

        assessmentEmailNotificationService.notifyResultPublished(savedResult, customEmailMessage, notifyStudent);
        return savedResult;
    }

    @Override
    public AssessmentResultReleaseResponse bulkPublishResults(
            Assessment assessment,
            Long publishedByUserId,
            boolean notifyStudents,
            String customEmailMessage) {
        if (assessment.getStatus() == AssessmentStatus.DRAFT) {
            throw new BusinessRuleException("Results cannot be released for a draft assessment");
        }

        List<AssessmentResult> unpublishedResults = assessmentResultRepository.findAllByAssessment_IdAndPublishedFalse(assessment.getId());
        int releasedCount = 0;
        int skippedCount = 0;
        List<AssessmentResult> releasedResults = new ArrayList<>();
        List<AssessmentAttempt> attemptsToUpdate = new ArrayList<>();

        for (AssessmentResult result : unpublishedResults) {
            if (result.getEvaluationStatus() == AssessmentEvaluationStatus.EVALUATED) {
                applyPublishMetadata(result, publishedByUserId);
                releasedResults.add(result);
                releasedCount++;

                AssessmentAttempt attempt = result.getAttempt();
                attempt.setStatus(AssessmentAttemptStatus.RESULT_PUBLISHED);
                attempt.setScore(result.getObtainedMarks());
                attempt.setPercentage(result.getPercentage());
                attempt.setPassed(result.getPassed());
                attemptsToUpdate.add(attempt);
            } else {
                skippedCount++;
            }
        }

        if (!releasedResults.isEmpty()) {
            assessmentResultRepository.saveAll(releasedResults);
            assessmentAttemptRepository.saveAll(attemptsToUpdate);
        }

        if (!releasedResults.isEmpty() && notifyStudents) {
            assessmentEmailNotificationService.notifyBulkResultsPublished(
                    assessment,
                    releasedResults,
                    customEmailMessage,
                    true);
        }

        return new AssessmentResultReleaseResponse(assessment.getId(), releasedCount, skippedCount);
    }

    private void applyPublishMetadata(AssessmentResult result, Long publishedByUserId) {
        result.setPublished(true);
        if (result.getPublishedAt() == null) {
            result.setPublishedAt(Instant.now());
        }
        if (publishedByUserId != null) {
            User publishedBy = userRepository.findById(publishedByUserId)
                    .orElseThrow(() -> new BusinessRuleException("Publisher not found"));
            result.setPublishedByUser(publishedBy);
        }
    }

    private AssessmentEvaluationStatus resolveEvaluationStatus(long subjectiveQuestionCount, long evaluatedSubjectiveCount) {
        if (subjectiveQuestionCount == 0) {
            return AssessmentEvaluationStatus.EVALUATED;
        }
        if (evaluatedSubjectiveCount == 0) {
            return AssessmentEvaluationStatus.PENDING;
        }
        if (evaluatedSubjectiveCount < subjectiveQuestionCount) {
            return AssessmentEvaluationStatus.PARTIALLY_EVALUATED;
        }
        return AssessmentEvaluationStatus.EVALUATED;
    }

    private String resolveGrade(BigDecimal percentage) {
        if (percentage == null) {
            return null;
        }
        if (percentage.compareTo(BigDecimal.valueOf(90)) >= 0) {
            return "A+";
        }
        if (percentage.compareTo(BigDecimal.valueOf(80)) >= 0) {
            return "A";
        }
        if (percentage.compareTo(BigDecimal.valueOf(70)) >= 0) {
            return "B";
        }
        if (percentage.compareTo(BigDecimal.valueOf(60)) >= 0) {
            return "C";
        }
        if (percentage.compareTo(BigDecimal.valueOf(50)) >= 0) {
            return "D";
        }
        return "F";
    }

    private boolean shouldPublishAutomatically(ResultPublishMode publishMode, AssessmentEvaluationStatus evaluationStatus) {
        return evaluationStatus == AssessmentEvaluationStatus.EVALUATED
                && (publishMode == ResultPublishMode.IMMEDIATE || publishMode == ResultPublishMode.AFTER_EVALUATION);
    }
}
