package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.dto.AssessmentAttemptDetailResponse;
import com.example.lms.academic.assessment.dto.AssessmentResultResponse;
import com.example.lms.academic.assessment.dto.PageResponse;
import com.example.lms.academic.assessment.dto.SaveAnswerRequest;
import com.example.lms.academic.assessment.dto.SaveAssessmentAnswersRequest;
import com.example.lms.academic.assessment.dto.StudentAssessmentDetailResponse;
import com.example.lms.academic.assessment.dto.StudentAssessmentSummaryResponse;
import com.example.lms.academic.assessment.dto.StudentQuestionAnswerRequest;
import com.example.lms.academic.assessment.dto.SubmitAssessmentRequest;
import com.example.lms.academic.assessment.email.AssessmentEmailNotificationService;
import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import com.example.lms.academic.assessment.entity.AssessmentAnswerOption;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.entity.AssessmentOption;
import com.example.lms.academic.assessment.entity.AssessmentQuestion;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import com.example.lms.academic.assessment.enums.AssessmentAnswerCorrectnessStatus;
import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.assessment.enums.AssessmentQuestionType;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.mapper.AssessmentAttemptMapper;
import com.example.lms.academic.assessment.mapper.AssessmentMapper;
import com.example.lms.academic.assessment.mapper.AssessmentResultMapper;
import com.example.lms.academic.assessment.repository.AssessmentAnswerRepository;
import com.example.lms.academic.assessment.repository.AssessmentAttemptRepository;
import com.example.lms.academic.assessment.repository.AssessmentQuestionRepository;
import com.example.lms.academic.assessment.repository.AssessmentRepository;
import com.example.lms.academic.assessment.repository.AssessmentResultRepository;
import com.example.lms.academic.assessment.validator.AssessmentValidator;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.repository.BatchTeacherRepository;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.common.exception.BusinessRuleException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.common.exception.ValidationException;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.entity.User;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional
public class AssessmentStudentServiceImpl implements AssessmentStudentService {

    private final AssessmentRepository assessmentRepository;
    private final AssessmentQuestionRepository assessmentQuestionRepository;
    private final AssessmentAttemptRepository assessmentAttemptRepository;
    private final AssessmentAnswerRepository assessmentAnswerRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final AssessmentMapper assessmentMapper;
    private final AssessmentAttemptMapper assessmentAttemptMapper;
    private final AssessmentResultMapper assessmentResultMapper;
    private final AssessmentValidator assessmentValidator;
    private final AssessmentAuthorizationService authorizationService;
    private final AssessmentAutoEvaluationService autoEvaluationService;
    private final AssessmentResultService assessmentResultService;
    private final AssessmentTimeCalculator timeCalculator;
    private final BatchTeacherRepository batchTeacherRepository;
    private final AssessmentEmailNotificationService assessmentEmailNotificationService;

    public AssessmentStudentServiceImpl(
            AssessmentRepository assessmentRepository,
            AssessmentQuestionRepository assessmentQuestionRepository,
            AssessmentAttemptRepository assessmentAttemptRepository,
            AssessmentAnswerRepository assessmentAnswerRepository,
            AssessmentResultRepository assessmentResultRepository,
            AssessmentMapper assessmentMapper,
            AssessmentAttemptMapper assessmentAttemptMapper,
            AssessmentResultMapper assessmentResultMapper,
            AssessmentValidator assessmentValidator,
            AssessmentAuthorizationService authorizationService,
            AssessmentAutoEvaluationService autoEvaluationService,
            AssessmentResultService assessmentResultService,
            AssessmentTimeCalculator timeCalculator,
            BatchTeacherRepository batchTeacherRepository,
            AssessmentEmailNotificationService assessmentEmailNotificationService) {
        this.assessmentRepository = assessmentRepository;
        this.assessmentQuestionRepository = assessmentQuestionRepository;
        this.assessmentAttemptRepository = assessmentAttemptRepository;
        this.assessmentAnswerRepository = assessmentAnswerRepository;
        this.assessmentResultRepository = assessmentResultRepository;
        this.assessmentMapper = assessmentMapper;
        this.assessmentAttemptMapper = assessmentAttemptMapper;
        this.assessmentResultMapper = assessmentResultMapper;
        this.assessmentValidator = assessmentValidator;
        this.authorizationService = authorizationService;
        this.autoEvaluationService = autoEvaluationService;
        this.assessmentResultService = assessmentResultService;
        this.timeCalculator = timeCalculator;
        this.batchTeacherRepository = batchTeacherRepository;
        this.assessmentEmailNotificationService = assessmentEmailNotificationService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StudentAssessmentSummaryResponse> listAssessments(
            AuthenticatedUser currentUser,
            Long courseId,
            Long batchId,
            String title,
            int page,
            int size) {
        authorizationService.requireStudent(currentUser);
        validateStudentFilters(currentUser, courseId, batchId);

        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "startAt"));
        var result = assessmentRepository.findStudentVisibleAssessments(
                currentUser.instituteId(),
                currentUser.id(),
                courseId,
                batchId,
                normalizeSearch(title),
                AssessmentStatus.PUBLISHED,
                pageable);

        List<Long> assessmentIds = result.getContent().stream().map(Assessment::getId).toList();
        Map<Long, Long> questionCountByAssessmentId = countMap(assessmentQuestionRepository.countByAssessmentIds(assessmentIds));
        Map<Long, Long> attemptCountByAssessmentId = new HashMap<>();
        Map<Long, AssessmentAttempt> latestAttemptByAssessmentId = new HashMap<>();

        if (!assessmentIds.isEmpty()) {
            for (AssessmentAttempt attempt : assessmentAttemptRepository.findStudentAttemptsForAssessmentIds(currentUser.id(), assessmentIds)) {
                Long assessmentId = attempt.getAssessment().getId();
                attemptCountByAssessmentId.merge(assessmentId, 1L, Long::sum);
                latestAttemptByAssessmentId.putIfAbsent(assessmentId, attempt);
            }
        }

        Map<Long, AssessmentResult> resultByAttemptId = mapResultsByAttemptId(assessmentResultRepository.findAllByAttempt_IdIn(
                latestAttemptByAssessmentId.values().stream().map(AssessmentAttempt::getId).toList()));
        Instant now = Instant.now();

        return new PageResponse<>(
                result.getContent().stream()
                        .map(assessment -> {
                            AssessmentAttempt latestAttempt = latestAttemptByAssessmentId.get(assessment.getId());
                            long attemptCount = attemptCountByAssessmentId.getOrDefault(assessment.getId(), 0L);
                            boolean canAttempt = canStartOrResumeAssessment(assessment, latestAttempt, attemptCount, now);
                            AssessmentResult latestResult = latestAttempt == null ? null : resultByAttemptId.get(latestAttempt.getId());
                            return assessmentMapper.toStudentSummaryResponse(
                                    assessment,
                                    questionCountByAssessmentId.getOrDefault(assessment.getId(), 0L),
                                    Math.max(assessment.getMaxAttempts() - attemptCount, 0),
                                    canAttempt,
                                    latestAttempt != null ? latestAttempt.getId() : null,
                                    latestAttempt != null ? latestAttempt.getStatus() : null,
                                    latestResult != null && (latestResult.getPublishedAt() != null || latestResult.isPublished()));
                        })
                        .toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isLast()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public StudentAssessmentDetailResponse getAssessment(AuthenticatedUser currentUser, Long assessmentId) {
        authorizationService.requireStudent(currentUser);
        Assessment assessment = authorizationService.getStudentVisibleAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        List<AssessmentQuestion> questions = assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(assessmentId);
        AssessmentAttempt latestAttempt = assessmentAttemptRepository
                .findTopByAssessment_IdAndStudent_IdOrderByAttemptNumberDesc(assessmentId, currentUser.id())
                .orElse(null);
        long attemptCount = assessmentAttemptRepository.countByAssessment_IdAndStudent_Id(assessmentId, currentUser.id());
        Instant now = Instant.now();

        return assessmentMapper.toStudentDetailResponse(
                assessment,
                questions,
                Math.max(assessment.getMaxAttempts() - attemptCount, 0),
                canStartOrResumeAssessment(assessment, latestAttempt, attemptCount, now),
                latestAttempt != null ? latestAttempt.getId() : null,
                latestAttempt != null ? latestAttempt.getStatus() : null,
                now
        );
    }

    @Override
    public AssessmentAttemptDetailResponse startAttempt(AuthenticatedUser currentUser, Long assessmentId) {
        authorizationService.requireStudent(currentUser);
        Assessment assessment = authorizationService.getStudentVisibleAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        Instant now = Instant.now();

        AssessmentAttempt latestAttempt = assessmentAttemptRepository
                .findTopByAssessment_IdAndStudent_IdOrderByAttemptNumberDesc(assessmentId, currentUser.id())
                .orElse(null);
        latestAttempt = autoSubmitIfExpired(latestAttempt, now);

        if (latestAttempt != null && latestAttempt.getStatus() == AssessmentAttemptStatus.IN_PROGRESS) {
            return buildAttemptDetail(latestAttempt, now);
        }

        validateCanStartAssessment(assessment, latestAttempt, now);

        int nextAttemptNumber = latestAttempt == null ? 1 : latestAttempt.getAttemptNumber() + 1;
        AssessmentAttempt attempt = AssessmentAttempt.builder()
                .assessment(assessment)
                .student(authorizationService.getStudent(currentUser.instituteId(), currentUser.id()))
                .batch(assessment.getBatch())
                .attemptNumber(nextAttemptNumber)
                .status(AssessmentAttemptStatus.IN_PROGRESS)
                .startedAt(now)
                .autoSubmitted(false)
                .timeSpentSeconds(0L)
                .build();
        AssessmentAttempt savedAttempt = assessmentAttemptRepository.save(attempt);

        List<AssessmentQuestion> questions = loadQuestionsForAttempt(assessment, savedAttempt);
        List<AssessmentAnswer> answers = new ArrayList<>();
        for (AssessmentQuestion question : questions) {
            answers.add(AssessmentAnswer.builder()
                    .attempt(savedAttempt)
                    .question(question)
                    .correctnessStatus(AssessmentAnswerCorrectnessStatus.PENDING)
                    .build());
        }
        assessmentAnswerRepository.saveAll(answers);

        return buildAttemptDetail(savedAttempt, now);
    }

    @Override
    public AssessmentAttemptDetailResponse saveAnswers(
            AuthenticatedUser currentUser,
            Long assessmentId,
            SaveAssessmentAnswersRequest request) {
        authorizationService.requireStudent(currentUser);
        AssessmentAttempt attempt = authorizationService.getStudentAttempt(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId,
                request.attemptId());
        Instant now = Instant.now();
        attempt = autoSubmitIfExpired(attempt, now);

        if (attempt.getStatus() != AssessmentAttemptStatus.IN_PROGRESS) {
            return buildAttemptDetail(attempt, now);
        }

        List<AssessmentQuestion> questions = assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(assessmentId);
        Map<Long, AssessmentQuestion> questionById = new HashMap<>();
        for (AssessmentQuestion question : questions) {
            questionById.put(question.getId(), question);
        }

        List<AssessmentAnswer> answers = assessmentAnswerRepository.findDetailedByAttemptId(attempt.getId());
        Map<Long, AssessmentAnswer> answerByQuestionId = new HashMap<>();
        for (AssessmentAnswer answer : answers) {
            answerByQuestionId.put(answer.getQuestion().getId(), answer);
        }

        Set<Long> processedQuestionIds = new HashSet<>();
        for (StudentQuestionAnswerRequest answerRequest : request.answers()) {
            if (!processedQuestionIds.add(answerRequest.questionId())) {
                throw new ValidationException("Duplicate question answers are not allowed");
            }
            AssessmentQuestion question = questionById.get(answerRequest.questionId());
            if (question == null) {
                throw new ValidationException("Question does not belong to this assessment");
            }

            assessmentValidator.validateAnswerPayload(question, answerRequest);
            AssessmentAnswer answer = answerByQuestionId.get(question.getId());
            if (answer == null) {
                throw new ValidationException("Question is not initialized for this attempt");
            }
            applyAnswerUpdate(question, answer, answerRequest);
        }

        assessmentAnswerRepository.saveAll(answers);
        return buildAttemptDetail(attempt, now);
    }

    @Override
    public AssessmentAttemptDetailResponse saveAnswer(
            AuthenticatedUser currentUser,
            Long attemptId,
            SaveAnswerRequest request) {
        AssessmentAttempt attempt = assessmentAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment attempt not found"));
        StudentQuestionAnswerRequest answerRequest = new StudentQuestionAnswerRequest(
                request.questionId(),
                request.answerText(),
                request.textAnswer(),
                request.selectedOptionIds());
        return saveAnswers(
                currentUser,
                attempt.getAssessment().getId(),
                new SaveAssessmentAnswersRequest(attemptId, List.of(answerRequest)));
    }

    @Override
    public AssessmentAttemptDetailResponse submitAssessment(
            AuthenticatedUser currentUser,
            Long assessmentId,
            SubmitAssessmentRequest request) {
        authorizationService.requireStudent(currentUser);
        AssessmentAttempt attempt = authorizationService.getStudentAttempt(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId,
                request.attemptId());
        Instant now = Instant.now();

        if (attempt.getStatus() == AssessmentAttemptStatus.IN_PROGRESS) {
            finalizeAttempt(
                    attempt,
                    timeCalculator.isExpired(attempt.getAssessment(), attempt, now)
                            ? timeCalculator.calculateDueAt(attempt.getAssessment(), attempt)
                            : now,
                    timeCalculator.isExpired(attempt.getAssessment(), attempt, now));
        }
        return buildAttemptDetail(attempt, now);
    }

    @Override
    public AssessmentAttemptDetailResponse submitAttempt(AuthenticatedUser currentUser, Long attemptId) {
        AssessmentAttempt attempt = assessmentAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment attempt not found"));
        return submitAssessment(
                currentUser,
                attempt.getAssessment().getId(),
                new SubmitAssessmentRequest(attemptId));
    }

    @Override
    public AssessmentAttemptDetailResponse getAttempt(
            AuthenticatedUser currentUser,
            Long assessmentId,
            Long attemptId) {
        authorizationService.requireStudent(currentUser);
        AssessmentAttempt attempt = authorizationService.getStudentAttempt(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId,
                attemptId);
        attempt = autoSubmitIfExpired(attempt, Instant.now());
        return buildAttemptDetail(attempt, Instant.now());
    }

    @Override
    @Transactional(readOnly = true)
    public AssessmentResultResponse getResult(AuthenticatedUser currentUser, Long assessmentId) {
        authorizationService.requireStudent(currentUser);
        Assessment assessment = assessmentRepository.findByIdAndInstitute_Id(assessmentId, currentUser.instituteId())
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found"));
        authorizationService.validateStudentAssignedToBatch(assessment.getBatch().getId(), currentUser.id(), currentUser.instituteId());

        AssessmentResult result = assessmentResultRepository.findTopByAssessment_IdAndStudent_IdOrderByAttempt_AttemptNumberDesc(
                        assessmentId,
                        currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException("Assessment result not found"));
        if (result.getPublishedAt() == null && !result.isPublished()) {
            throw new BusinessRuleException("Result is not yet published");
        }

        List<AssessmentAnswer> answers = assessmentAnswerRepository.findDetailedByAttemptId(result.getAttempt().getId());
        return assessmentResultMapper.toStudentResultResponse(assessment, result, answers);
    }

    @Override
    @Transactional(readOnly = true)
    public AssessmentResultResponse getResultByAttempt(AuthenticatedUser currentUser, Long attemptId) {
        authorizationService.requireStudent(currentUser);
        AssessmentAttempt attempt = assessmentAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment attempt not found"));
        if (!attempt.getStudent().getId().equals(currentUser.id())
                || !attempt.getAssessment().getInstitute().getId().equals(currentUser.instituteId())) {
            throw new BusinessRuleException("Assessment attempt does not belong to you");
        }
        AssessmentResult result = assessmentResultRepository.findByAttempt_Id(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment result not found"));
        if (result.getPublishedAt() == null && !result.isPublished()) {
            throw new BusinessRuleException("Result is not yet published");
        }
        List<AssessmentAnswer> answers = assessmentAnswerRepository.findDetailedByAttemptId(attemptId);
        return assessmentResultMapper.toStudentResultResponse(attempt.getAssessment(), result, answers);
    }

    private void applyAnswerUpdate(
            AssessmentQuestion question,
            AssessmentAnswer answer,
            StudentQuestionAnswerRequest request) {
        answer.setAwardedMarks(null);
        answer.setEvaluatorFeedback(null);
        answer.setEvaluatedByUser(null);
        answer.setEvaluatedAt(null);
        answer.setCorrectnessStatus(AssessmentAnswerCorrectnessStatus.PENDING);

        if (question.getQuestionType() == AssessmentQuestionType.SINGLE_CHOICE
                || question.getQuestionType() == AssessmentQuestionType.MULTIPLE_CHOICE
                || question.getQuestionType() == AssessmentQuestionType.TRUE_FALSE) {
            List<Long> selectedOptionIds = request.selectedOptionIds() == null ? List.of() : request.selectedOptionIds();
            answer.setAnswerText(selectedOptionIds.isEmpty()
                    ? null
                    : selectedOptionIds.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
            answer.setSubjectiveAnswerText(null);
            answer.replaceSelectedOptions(buildSelectedOptions(question, selectedOptionIds));
            return;
        }

        String subjectiveText = StringUtils.hasText(request.subjectiveAnswerText())
                ? request.subjectiveAnswerText().trim()
                : StringUtils.hasText(request.answerText()) ? request.answerText().trim() : null;
        answer.setAnswerText(null);
        answer.setSubjectiveAnswerText(subjectiveText);
        answer.replaceSelectedOptions(List.of());
    }

    private List<AssessmentAnswerOption> buildSelectedOptions(AssessmentQuestion question, List<Long> selectedOptionIds) {
        Map<Long, AssessmentOption> optionById = new HashMap<>();
        for (AssessmentOption option : question.getOptions()) {
            optionById.put(option.getId(), option);
        }

        List<AssessmentAnswerOption> selectedOptions = new ArrayList<>();
        for (Long selectedOptionId : selectedOptionIds) {
            AssessmentOption option = optionById.get(selectedOptionId);
            if (option == null) {
                throw new ValidationException("Selected option does not belong to the question");
            }
            selectedOptions.add(AssessmentAnswerOption.builder().option(option).build());
        }
        return selectedOptions;
    }

    private AssessmentAttempt autoSubmitIfExpired(AssessmentAttempt attempt, Instant now) {
        if (attempt != null
                && attempt.getStatus() == AssessmentAttemptStatus.IN_PROGRESS
                && timeCalculator.isExpired(attempt.getAssessment(), attempt, now)) {
            finalizeAttempt(attempt, timeCalculator.calculateDueAt(attempt.getAssessment(), attempt), true);
        }
        return attempt;
    }

    private void finalizeAttempt(AssessmentAttempt attempt, Instant submittedAt, boolean autoSubmitted) {
        if (attempt.getStatus() != AssessmentAttemptStatus.IN_PROGRESS) {
            return;
        }

        List<AssessmentAnswer> answers = assessmentAnswerRepository.findDetailedByAttemptId(attempt.getId());
        attempt.setSubmittedAt(submittedAt);
        attempt.setAutoSubmitted(autoSubmitted);
        attempt.setStatus(AssessmentAttemptStatus.SUBMITTED);
        long timeTakenSeconds = Math.max(Duration.between(attempt.getStartedAt(), submittedAt).getSeconds(), 0L);
        attempt.setTimeSpentSeconds(timeTakenSeconds);
        attempt.setTimeTakenSeconds(timeTakenSeconds);

        autoEvaluationService.evaluateAnswers(attempt, answers);
        assessmentAnswerRepository.saveAll(answers);
        boolean manualEvaluationPending = answers.stream()
                .anyMatch(answer -> answer.getCorrectnessStatus() == AssessmentAnswerCorrectnessStatus.PENDING);
        attempt.setStatus(manualEvaluationPending
                ? AssessmentAttemptStatus.MANUAL_EVALUATION_PENDING
                : AssessmentAttemptStatus.AUTO_EVALUATED);

        AssessmentResult result = assessmentResultService.recalculateResult(attempt, answers, null);
        if (result != null) {
            attempt.setScore(result.getObtainedMarks());
            attempt.setPercentage(result.getPercentage());
            attempt.setPassed(result.getPassed());
            if (result.getPublishedAt() != null || result.isPublished()) {
                attempt.setStatus(AssessmentAttemptStatus.RESULT_PUBLISHED);
            }
        }
        assessmentAttemptRepository.save(attempt);

        if (manualEvaluationPending) {
            List<User> teachers = batchTeacherRepository.findTeachersByBatchIdAndInstituteId(
                    attempt.getBatch().getId(),
                    attempt.getAssessment().getInstitute().getId());
            assessmentEmailNotificationService.notifyManualEvaluationPending(
                    attempt.getAssessment(),
                    attempt,
                    teachers);
        }
    }

    private AssessmentAttemptDetailResponse buildAttemptDetail(AssessmentAttempt attempt, Instant now) {
        List<AssessmentQuestion> questions = loadQuestionsForAttempt(attempt.getAssessment(), attempt);
        List<AssessmentAnswer> answers = assessmentAnswerRepository.findDetailedByAttemptId(attempt.getId());
        AssessmentResult result = assessmentResultRepository.findByAttempt_Id(attempt.getId()).orElse(null);
        boolean revealEvaluation = result != null && (result.getPublishedAt() != null || result.isPublished());
        return assessmentAttemptMapper.toAttemptDetailResponse(attempt, questions, answers, result, now, revealEvaluation);
    }

    private List<AssessmentQuestion> loadQuestionsForAttempt(Assessment assessment, AssessmentAttempt attempt) {
        List<AssessmentQuestion> questions = new ArrayList<>(
                assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(assessment.getId()));
        if (assessment.isShuffleQuestions()) {
            Collections.shuffle(questions, new Random(attempt.getId()));
        }
        if (assessment.isShuffleOptions()) {
            for (AssessmentQuestion question : questions) {
                if (question.getOptions() != null && !question.getOptions().isEmpty()) {
                    Collections.shuffle(question.getOptions(), new Random(attempt.getId() + question.getId()));
                }
            }
        }
        return questions;
    }

    private void validateCanStartAssessment(Assessment assessment, AssessmentAttempt latestAttempt, Instant now) {
        long attemptCount = latestAttempt == null ? 0 : latestAttempt.getAttemptNumber();
        if (assessment.getStatus() != AssessmentStatus.PUBLISHED) {
            throw new BusinessRuleException("Only published assessments can be attempted");
        }
        if (now.isBefore(assessment.getStartAt())) {
            throw new BusinessRuleException("Assessment has not started yet");
        }
        if (!assessment.isAllowLateSubmission() && !now.isBefore(assessment.getEndAt())) {
            throw new BusinessRuleException("Assessment can no longer be started");
        }
        if (attemptCount >= assessment.getMaxAttempts()) {
            throw new BusinessRuleException("Maximum attempt limit reached");
        }
    }

    private boolean canStartOrResumeAssessment(
            Assessment assessment,
            AssessmentAttempt latestAttempt,
            long attemptCount,
            Instant now) {
        if (latestAttempt != null
                && latestAttempt.getStatus() == AssessmentAttemptStatus.IN_PROGRESS
                && !timeCalculator.isExpired(assessment, latestAttempt, now)) {
            return true;
        }
        if (assessment.getStatus() != AssessmentStatus.PUBLISHED) {
            return false;
        }
        if (now.isBefore(assessment.getStartAt())) {
            return false;
        }
        if (!assessment.isAllowLateSubmission() && !now.isBefore(assessment.getEndAt())) {
            return false;
        }
        return attemptCount < assessment.getMaxAttempts();
    }

    private void validateStudentFilters(AuthenticatedUser currentUser, Long courseId, Long batchId) {
        Course course = null;
        if (courseId != null) {
            course = authorizationService.getCourse(currentUser.instituteId(), courseId);
        }
        if (batchId != null) {
            Batch batch = authorizationService.getBatch(currentUser.instituteId(), batchId);
            authorizationService.validateStudentAssignedToBatch(batchId, currentUser.id(), currentUser.instituteId());
            if (course != null) {
                authorizationService.validateBatchCourseMapping(batch, course);
            }
        }
    }

    private Map<Long, Long> countMap(List<Object[]> rows) {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : rows) {
            counts.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return counts;
    }

    private Map<Long, AssessmentResult> mapResultsByAttemptId(List<AssessmentResult> results) {
        Map<Long, AssessmentResult> resultByAttemptId = new HashMap<>();
        for (AssessmentResult result : results) {
            resultByAttemptId.put(result.getAttempt().getId(), result);
        }
        return resultByAttemptId;
    }

    private String normalizeSearch(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
