package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.dto.AssessmentResultReleaseResponse;
import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import com.example.lms.academic.assessment.enums.AssessmentEvaluationStatus;
import com.example.lms.academic.assessment.enums.AssessmentQuestionType;
import com.example.lms.academic.assessment.enums.AssessmentResultStatus;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.enums.ResultPublishMode;
import com.example.lms.academic.assessment.repository.AssessmentResultRepository;
import com.example.lms.common.exception.BusinessRuleException;
import com.example.lms.notification.email.EmailNotificationService;
import com.example.lms.user.entity.User;
import com.example.lms.user.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AssessmentResultServiceImpl implements AssessmentResultService {

    private final AssessmentResultRepository assessmentResultRepository;
    private final UserRepository userRepository;
    private final EmailNotificationService emailNotificationService;

    public AssessmentResultServiceImpl(
            AssessmentResultRepository assessmentResultRepository,
            UserRepository userRepository,
            EmailNotificationService emailNotificationService) {
        this.assessmentResultRepository = assessmentResultRepository;
        this.userRepository = userRepository;
        this.emailNotificationService = emailNotificationService;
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
                        .build());
        boolean previouslyPublished = result.getPublishedAt() != null;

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

        result.setTotalMarks(assessment.getTotalMarks());
        result.setObtainedMarks(obtainedMarks);
        result.setPercentage(percentage);
        result.setResultStatus(obtainedMarks.compareTo(assessment.getPassMarks()) >= 0
                ? AssessmentResultStatus.PASS
                : AssessmentResultStatus.FAIL);
        result.setEvaluationStatus(evaluationStatus);

        if (evaluatedByUserId != null) {
            User evaluator = userRepository.findById(evaluatedByUserId)
                    .orElseThrow(() -> new BusinessRuleException("Evaluator not found"));
            result.setEvaluatedBy(evaluator);
        }

        if (shouldPublishAutomatically(assessment.getResultPublishMode(), evaluationStatus) && result.getPublishedAt() == null) {
            result.setPublishedAt(Instant.now());
        }

        if (evaluationStatus == AssessmentEvaluationStatus.EVALUATED && attempt.getStatus() != com.example.lms.academic.assessment.enums.AssessmentAttemptStatus.IN_PROGRESS) {
            attempt.setStatus(com.example.lms.academic.assessment.enums.AssessmentAttemptStatus.EVALUATED);
        }

        AssessmentResult savedResult = assessmentResultRepository.save(result);
        if (!previouslyPublished && savedResult.getPublishedAt() != null) {
            emailNotificationService.notifyAssessmentResultPublished(savedResult);
        }
        return savedResult;
    }

    @Override
    public AssessmentResultReleaseResponse releaseResults(Assessment assessment) {
        if (assessment.getStatus() == AssessmentStatus.DRAFT) {
            throw new BusinessRuleException("Results cannot be released for a draft assessment");
        }

        List<AssessmentResult> unpublishedResults = assessmentResultRepository.findAllByAssessment_IdAndPublishedAtIsNull(assessment.getId());
        int releasedCount = 0;
        int skippedCount = 0;
        Instant publishedAt = Instant.now();

        for (AssessmentResult result : unpublishedResults) {
            if (result.getEvaluationStatus() == AssessmentEvaluationStatus.EVALUATED) {
                result.setPublishedAt(publishedAt);
                releasedCount++;
            } else {
                skippedCount++;
            }
        }

        if (!unpublishedResults.isEmpty()) {
            assessmentResultRepository.saveAll(unpublishedResults);
        }
        unpublishedResults.stream()
                .filter(result -> result.getEvaluationStatus() == AssessmentEvaluationStatus.EVALUATED)
                .forEach(emailNotificationService::notifyAssessmentResultPublished);

        return new AssessmentResultReleaseResponse(assessment.getId(), releasedCount, skippedCount);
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

    private boolean shouldPublishAutomatically(ResultPublishMode publishMode, AssessmentEvaluationStatus evaluationStatus) {
        return evaluationStatus == AssessmentEvaluationStatus.EVALUATED
                && (publishMode == ResultPublishMode.IMMEDIATE || publishMode == ResultPublishMode.AFTER_EVALUATION);
    }
}
