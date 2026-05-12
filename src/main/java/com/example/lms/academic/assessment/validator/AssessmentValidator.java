package com.example.lms.academic.assessment.validator;

import com.example.lms.academic.assessment.dto.AssessmentOptionRequest;
import com.example.lms.academic.assessment.dto.CreateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.dto.CreateAssessmentRequest;
import com.example.lms.academic.assessment.dto.StudentQuestionAnswerRequest;
import com.example.lms.academic.assessment.dto.UpdateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.dto.UpdateAssessmentRequest;
import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentOption;
import com.example.lms.academic.assessment.entity.AssessmentQuestion;
import com.example.lms.academic.assessment.enums.AssessmentQuestionType;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.common.exception.BusinessRuleException;
import com.example.lms.common.exception.ValidationException;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class AssessmentValidator {

    public void validateAssessmentRequest(CreateAssessmentRequest request) {
        validateAssessmentRequest(
                request.startAt(),
                request.endAt(),
                request.totalMarks(),
                request.passMarks(),
                request.durationMinutes(),
                request.maxAttempts());
    }

    public void validateAssessmentRequest(UpdateAssessmentRequest request) {
        validateAssessmentRequest(
                request.startAt(),
                request.endAt(),
                request.totalMarks(),
                request.passMarks(),
                request.durationMinutes(),
                request.maxAttempts());
    }

    public void validateQuestionRequest(CreateAssessmentQuestionRequest request) {
        validateQuestionRequest(
                request.questionType(),
                request.marks(),
                request.negativeMarks(),
                request.sortOrder(),
                request.options());
    }

    public void validateQuestionRequest(UpdateAssessmentQuestionRequest request) {
        validateQuestionRequest(
                request.questionType(),
                request.marks(),
                request.negativeMarks(),
                request.sortOrder(),
                request.options());
    }

    public void validateDraftEditable(Assessment assessment) {
        if (assessment.getStatus() != AssessmentStatus.DRAFT) {
            throw new BusinessRuleException("Only draft assessments can be modified");
        }
    }

    public void validatePublishable(Assessment assessment, List<AssessmentQuestion> questions, BigDecimal questionTotalMarks) {
        if (assessment.getStatus() != AssessmentStatus.DRAFT) {
            throw new BusinessRuleException("Only draft assessments can be published");
        }
        if (questions.isEmpty()) {
            throw new BusinessRuleException("At least one question is required before publishing");
        }
        if (questionTotalMarks == null || questionTotalMarks.compareTo(assessment.getTotalMarks()) != 0) {
            throw new BusinessRuleException("Sum of question marks must match assessment total marks");
        }
        if (assessment.getPassMarks().compareTo(assessment.getTotalMarks()) > 0) {
            throw new BusinessRuleException("Pass marks cannot exceed total marks");
        }
        questions.forEach(this::validateQuestionConfigurationForPublish);
    }

    public void validateAnswerPayload(AssessmentQuestion question, StudentQuestionAnswerRequest request) {
        switch (question.getQuestionType()) {
            case SINGLE_CHOICE, MULTIPLE_CHOICE, TRUE_FALSE -> {
                if (request.selectedOptionIds() == null) {
                    return;
                }
                Set<Long> uniqueOptionIds = new HashSet<>(request.selectedOptionIds());
                if (uniqueOptionIds.size() != request.selectedOptionIds().size()) {
                    throw new ValidationException("Duplicate option selections are not allowed");
                }
                if ((question.getQuestionType() == AssessmentQuestionType.SINGLE_CHOICE
                        || question.getQuestionType() == AssessmentQuestionType.TRUE_FALSE)
                        && uniqueOptionIds.size() > 1) {
                    throw new ValidationException("Only one option can be selected for this question");
                }
            }
            case SHORT_ANSWER, LONG_ANSWER -> {
                if (request.selectedOptionIds() != null && !request.selectedOptionIds().isEmpty()) {
                    throw new ValidationException("Option selections are not allowed for subjective questions");
                }
                if (StringUtils.hasText(request.answerText()) && StringUtils.hasText(request.subjectiveAnswerText())) {
                    throw new ValidationException("Provide either answerText or subjectiveAnswerText, not both");
                }
            }
        }
    }

    private void validateAssessmentRequest(
            java.time.Instant startAt,
            java.time.Instant endAt,
            BigDecimal totalMarks,
            BigDecimal passMarks,
            Integer durationMinutes,
            Integer maxAttempts) {
        if (endAt.isBefore(startAt) || endAt.equals(startAt)) {
            throw new ValidationException("Assessment end time must be after start time");
        }
        if (passMarks.compareTo(totalMarks) > 0) {
            throw new ValidationException("Pass marks cannot exceed total marks");
        }
        if (durationMinutes <= 0) {
            throw new ValidationException("Duration must be greater than zero");
        }
        if (maxAttempts <= 0) {
            throw new ValidationException("Maximum attempts must be greater than zero");
        }
    }

    private void validateQuestionRequest(
            AssessmentQuestionType questionType,
            BigDecimal marks,
            BigDecimal negativeMarks,
            Integer sortOrder,
            List<AssessmentOptionRequest> options) {
        if (marks.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Question marks must be greater than zero");
        }
        if (negativeMarks != null && negativeMarks.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("Negative marks must be zero or greater");
        }
        if (sortOrder <= 0) {
            throw new ValidationException("Sort order must be greater than zero");
        }

        switch (questionType) {
            case SINGLE_CHOICE -> validateSingleChoiceOptions(options);
            case MULTIPLE_CHOICE -> validateMultipleChoiceOptions(options);
            case TRUE_FALSE -> validateTrueFalseOptions(options);
            case SHORT_ANSWER, LONG_ANSWER -> validateSubjectiveOptions(options);
        }
    }

    private void validateQuestionConfigurationForPublish(AssessmentQuestion question) {
        List<AssessmentOption> options = question.getOptions();
        switch (question.getQuestionType()) {
            case SINGLE_CHOICE -> {
                if (options.size() < 2) {
                    throw new BusinessRuleException("Single choice questions must have at least two options");
                }
                long correctCount = options.stream().filter(AssessmentOption::isCorrect).count();
                if (correctCount != 1) {
                    throw new BusinessRuleException("Single choice questions must have exactly one correct option");
                }
            }
            case MULTIPLE_CHOICE -> {
                if (options.size() < 2) {
                    throw new BusinessRuleException("Multiple choice questions must have at least two options");
                }
                long correctCount = options.stream().filter(AssessmentOption::isCorrect).count();
                if (correctCount < 1) {
                    throw new BusinessRuleException("Multiple choice questions must have at least one correct option");
                }
            }
            case TRUE_FALSE -> {
                if (options.size() != 2) {
                    throw new BusinessRuleException("True/false questions must have exactly two options");
                }
                long correctCount = options.stream().filter(AssessmentOption::isCorrect).count();
                if (correctCount != 1) {
                    throw new BusinessRuleException("True/false questions must have exactly one correct option");
                }
            }
            case SHORT_ANSWER, LONG_ANSWER -> {
                if (!options.isEmpty()) {
                    throw new BusinessRuleException("Subjective questions cannot contain options");
                }
            }
        }
    }

    private void validateSingleChoiceOptions(List<AssessmentOptionRequest> options) {
        requireOptionSet(options, "Single choice questions require options");
        validateOptionSortOrders(options);
        long correctCount = options.stream().filter(option -> Boolean.TRUE.equals(option.isCorrect())).count();
        if (options.size() < 2 || correctCount != 1) {
            throw new ValidationException("Single choice questions must have at least two options and exactly one correct option");
        }
    }

    private void validateMultipleChoiceOptions(List<AssessmentOptionRequest> options) {
        requireOptionSet(options, "Multiple choice questions require options");
        validateOptionSortOrders(options);
        long correctCount = options.stream().filter(option -> Boolean.TRUE.equals(option.isCorrect())).count();
        if (options.size() < 2 || correctCount < 1) {
            throw new ValidationException("Multiple choice questions must have at least two options and at least one correct option");
        }
    }

    private void validateTrueFalseOptions(List<AssessmentOptionRequest> options) {
        requireOptionSet(options, "True/false questions require options");
        validateOptionSortOrders(options);
        long correctCount = options.stream().filter(option -> Boolean.TRUE.equals(option.isCorrect())).count();
        if (options.size() != 2 || correctCount != 1) {
            throw new ValidationException("True/false questions must have exactly two options and exactly one correct option");
        }
    }

    private void validateSubjectiveOptions(List<AssessmentOptionRequest> options) {
        if (options != null && !options.isEmpty()) {
            throw new ValidationException("Subjective questions must not define options");
        }
    }

    private void requireOptionSet(List<AssessmentOptionRequest> options, String message) {
        if (options == null || options.isEmpty()) {
            throw new ValidationException(message);
        }
    }

    private void validateOptionSortOrders(List<AssessmentOptionRequest> options) {
        Set<Integer> sortOrders = new HashSet<>();
        for (AssessmentOptionRequest option : options) {
            if (!sortOrders.add(option.sortOrder())) {
                throw new ValidationException("Option sort orders must be unique");
            }
        }
    }
}
