package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.dto.AssessmentResultReleaseResponse;
import com.example.lms.academic.assessment.dto.AssessmentSubmissionDetailResponse;
import com.example.lms.academic.assessment.dto.AssessmentSubmissionSummaryResponse;
import com.example.lms.academic.assessment.dto.AssessmentSummaryResponse;
import com.example.lms.academic.assessment.dto.CreateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.dto.CreateAssessmentRequest;
import com.example.lms.academic.assessment.dto.EvaluateAssessmentAttemptRequest;
import com.example.lms.academic.assessment.dto.PageResponse;
import com.example.lms.academic.assessment.dto.TeacherAssessmentDetailResponse;
import com.example.lms.academic.assessment.dto.UpdateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.dto.UpdateAssessmentRequest;
import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import com.example.lms.academic.assessment.entity.AssessmentOption;
import com.example.lms.academic.assessment.entity.AssessmentQuestion;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.assessment.enums.AssessmentAnswerCorrectnessStatus;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.mapper.AssessmentAttemptMapper;
import com.example.lms.academic.assessment.mapper.AssessmentMapper;
import com.example.lms.academic.assessment.repository.AssessmentAnswerRepository;
import com.example.lms.academic.assessment.repository.AssessmentAttemptRepository;
import com.example.lms.academic.assessment.repository.AssessmentQuestionRepository;
import com.example.lms.academic.assessment.repository.AssessmentRepository;
import com.example.lms.academic.assessment.repository.AssessmentResultRepository;
import com.example.lms.academic.assessment.validator.AssessmentValidator;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.common.exception.ConflictException;
import com.example.lms.notification.email.EmailNotificationService;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.entity.User;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional
public class AssessmentTeacherServiceImpl implements AssessmentTeacherService {

    private final AssessmentRepository assessmentRepository;
    private final AssessmentQuestionRepository assessmentQuestionRepository;
    private final AssessmentAttemptRepository assessmentAttemptRepository;
    private final AssessmentAnswerRepository assessmentAnswerRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final AssessmentMapper assessmentMapper;
    private final AssessmentAttemptMapper assessmentAttemptMapper;
    private final AssessmentValidator assessmentValidator;
    private final AssessmentAuthorizationService authorizationService;
    private final AssessmentManualEvaluationService manualEvaluationService;
    private final AssessmentResultService assessmentResultService;
    private final BatchStudentRepository batchStudentRepository;
    private final EmailNotificationService emailNotificationService;

    public AssessmentTeacherServiceImpl(
            AssessmentRepository assessmentRepository,
            AssessmentQuestionRepository assessmentQuestionRepository,
            AssessmentAttemptRepository assessmentAttemptRepository,
            AssessmentAnswerRepository assessmentAnswerRepository,
            AssessmentResultRepository assessmentResultRepository,
            AssessmentMapper assessmentMapper,
            AssessmentAttemptMapper assessmentAttemptMapper,
            AssessmentValidator assessmentValidator,
            AssessmentAuthorizationService authorizationService,
            AssessmentManualEvaluationService manualEvaluationService,
            AssessmentResultService assessmentResultService,
            BatchStudentRepository batchStudentRepository,
            EmailNotificationService emailNotificationService) {
        this.assessmentRepository = assessmentRepository;
        this.assessmentQuestionRepository = assessmentQuestionRepository;
        this.assessmentAttemptRepository = assessmentAttemptRepository;
        this.assessmentAnswerRepository = assessmentAnswerRepository;
        this.assessmentResultRepository = assessmentResultRepository;
        this.assessmentMapper = assessmentMapper;
        this.assessmentAttemptMapper = assessmentAttemptMapper;
        this.assessmentValidator = assessmentValidator;
        this.authorizationService = authorizationService;
        this.manualEvaluationService = manualEvaluationService;
        this.assessmentResultService = assessmentResultService;
        this.batchStudentRepository = batchStudentRepository;
        this.emailNotificationService = emailNotificationService;
    }

    @Override
    public TeacherAssessmentDetailResponse createAssessment(AuthenticatedUser currentUser, CreateAssessmentRequest request) {
        authorizationService.requireTeacher(currentUser);
        assessmentValidator.validateAssessmentRequest(request);

        Course course = authorizationService.getCourse(currentUser.instituteId(), request.courseId());
        Batch batch = authorizationService.getBatch(currentUser.instituteId(), request.batchId());
        authorizationService.validateBatchCourseMapping(batch, course);
        authorizationService.validateTeacherAssignedToBatch(batch.getId(), currentUser.id(), currentUser.instituteId());
        User teacher = authorizationService.getTeacher(currentUser.instituteId(), currentUser.id());

        Assessment assessment = Assessment.builder()
                .institute(batch.getInstitute())
                .course(course)
                .batch(batch)
                .createdByUser(teacher)
                .title(request.title().trim())
                .description(normalizeOptionalText(request.description()))
                .instructions(normalizeOptionalText(request.instructions()))
                .type(request.type())
                .totalMarks(request.totalMarks())
                .passMarks(request.passMarks())
                .durationMinutes(request.durationMinutes())
                .startAt(request.startAt())
                .endAt(request.endAt())
                .maxAttempts(request.maxAttempts())
                .allowLateSubmission(Boolean.TRUE.equals(request.allowLateSubmission()))
                .shuffleQuestions(Boolean.TRUE.equals(request.shuffleQuestions()))
                .resultPublishMode(request.resultPublishMode())
                .status(AssessmentStatus.DRAFT)
                .build();

        Assessment savedAssessment = assessmentRepository.save(assessment);
        return assessmentMapper.toTeacherDetailResponse(savedAssessment, List.of());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AssessmentSummaryResponse> listAssessments(
            AuthenticatedUser currentUser,
            Long courseId,
            Long batchId,
            AssessmentStatus status,
            String title,
            int page,
            int size) {
        authorizationService.requireTeacher(currentUser);
        validateTeacherFilters(currentUser, courseId, batchId);

        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = assessmentRepository.findTeacherAssessments(
                currentUser.instituteId(),
                currentUser.id(),
                courseId,
                batchId,
                status,
                normalizeSearch(title),
                pageable);

        Map<Long, Long> questionCountByAssessmentId = countMap(assessmentQuestionRepository.countByAssessmentIds(
                result.getContent().stream().map(Assessment::getId).toList()));

        return new PageResponse<>(
                result.getContent().stream()
                        .map(assessment -> assessmentMapper.toSummaryResponse(
                                assessment,
                                questionCountByAssessmentId.getOrDefault(assessment.getId(), 0L)))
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
    public TeacherAssessmentDetailResponse getAssessment(AuthenticatedUser currentUser, Long assessmentId) {
        authorizationService.requireTeacher(currentUser);
        Assessment assessment = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        return assessmentMapper.toTeacherDetailResponse(
                assessment,
                assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(assessmentId));
    }

    @Override
    public TeacherAssessmentDetailResponse updateAssessment(
            AuthenticatedUser currentUser,
            Long assessmentId,
            UpdateAssessmentRequest request) {
        authorizationService.requireTeacher(currentUser);
        assessmentValidator.validateAssessmentRequest(request);

        Assessment assessment = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        assessmentValidator.validateDraftEditable(assessment);

        Course course = authorizationService.getCourse(currentUser.instituteId(), request.courseId());
        Batch batch = authorizationService.getBatch(currentUser.instituteId(), request.batchId());
        authorizationService.validateBatchCourseMapping(batch, course);
        authorizationService.validateTeacherAssignedToBatch(batch.getId(), currentUser.id(), currentUser.instituteId());

        assessment.setCourse(course);
        assessment.setBatch(batch);
        assessment.setTitle(request.title().trim());
        assessment.setDescription(normalizeOptionalText(request.description()));
        assessment.setInstructions(normalizeOptionalText(request.instructions()));
        assessment.setType(request.type());
        assessment.setTotalMarks(request.totalMarks());
        assessment.setPassMarks(request.passMarks());
        assessment.setDurationMinutes(request.durationMinutes());
        assessment.setStartAt(request.startAt());
        assessment.setEndAt(request.endAt());
        assessment.setMaxAttempts(request.maxAttempts());
        assessment.setAllowLateSubmission(Boolean.TRUE.equals(request.allowLateSubmission()));
        assessment.setShuffleQuestions(Boolean.TRUE.equals(request.shuffleQuestions()));
        assessment.setResultPublishMode(request.resultPublishMode());

        Assessment savedAssessment = assessmentRepository.save(assessment);
        return assessmentMapper.toTeacherDetailResponse(
                savedAssessment,
                assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(savedAssessment.getId()));
    }

    @Override
    public TeacherAssessmentDetailResponse addQuestion(
            AuthenticatedUser currentUser,
            Long assessmentId,
            CreateAssessmentQuestionRequest request) {
        authorizationService.requireTeacher(currentUser);
        assessmentValidator.validateQuestionRequest(request);

        Assessment assessment = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        assessmentValidator.validateDraftEditable(assessment);

        if (assessmentQuestionRepository.existsByAssessment_IdAndSortOrder(assessmentId, request.sortOrder())) {
            throw new ConflictException("Question sort order already exists for this assessment");
        }

        AssessmentQuestion question = AssessmentQuestion.builder()
                .assessment(assessment)
                .questionText(request.questionText().trim())
                .questionType(request.questionType())
                .marks(request.marks())
                .negativeMarks(request.negativeMarks() == null ? BigDecimal.ZERO : request.negativeMarks())
                .sortOrder(request.sortOrder())
                .requiredFlag(request.requiredFlag() == null || request.requiredFlag())
                .answerKeyText(normalizeOptionalText(request.answerKeyText()))
                .explanation(normalizeOptionalText(request.explanation()))
                .build();
        question.replaceOptions(toOptionEntities(request.options()));

        assessmentQuestionRepository.save(question);
        return assessmentMapper.toTeacherDetailResponse(
                assessment,
                assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(assessmentId));
    }

    @Override
    public TeacherAssessmentDetailResponse updateQuestion(
            AuthenticatedUser currentUser,
            Long assessmentId,
            Long questionId,
            UpdateAssessmentQuestionRequest request) {
        authorizationService.requireTeacher(currentUser);
        assessmentValidator.validateQuestionRequest(request);

        Assessment assessment = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        assessmentValidator.validateDraftEditable(assessment);

        AssessmentQuestion question = assessmentQuestionRepository.findByIdAndAssessment_Id(questionId, assessmentId)
                .orElseThrow(() -> new com.example.lms.common.exception.ResourceNotFoundException("Question not found"));

        if (assessmentQuestionRepository.existsByAssessment_IdAndSortOrderAndIdNot(assessmentId, request.sortOrder(), questionId)) {
            throw new ConflictException("Question sort order already exists for this assessment");
        }

        question.setQuestionText(request.questionText().trim());
        question.setQuestionType(request.questionType());
        question.setMarks(request.marks());
        question.setNegativeMarks(request.negativeMarks() == null ? BigDecimal.ZERO : request.negativeMarks());
        question.setSortOrder(request.sortOrder());
        question.setRequiredFlag(request.requiredFlag() == null || request.requiredFlag());
        question.setAnswerKeyText(normalizeOptionalText(request.answerKeyText()));
        question.setExplanation(normalizeOptionalText(request.explanation()));
        question.replaceOptions(toOptionEntities(request.options()));

        assessmentQuestionRepository.save(question);
        return assessmentMapper.toTeacherDetailResponse(
                assessment,
                assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(assessmentId));
    }

    @Override
    public TeacherAssessmentDetailResponse publishAssessment(AuthenticatedUser currentUser, Long assessmentId) {
        authorizationService.requireTeacher(currentUser);
        Assessment assessment = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        List<AssessmentQuestion> questions = assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(assessmentId);
        assessmentValidator.validatePublishable(
                assessment,
                questions,
                assessmentQuestionRepository.sumMarksByAssessmentId(assessmentId));

        assessment.setStatus(AssessmentStatus.PUBLISHED);
        Assessment savedAssessment = assessmentRepository.save(assessment);
        emailNotificationService.notifyAssessmentPublished(
                savedAssessment,
                batchStudentRepository.findStudentsByBatchIdAndInstituteId(
                        savedAssessment.getBatch().getId(),
                        savedAssessment.getInstitute().getId()
                )
        );
        return assessmentMapper.toTeacherDetailResponse(savedAssessment, questions);
    }

    @Override
    public TeacherAssessmentDetailResponse closeAssessment(AuthenticatedUser currentUser, Long assessmentId) {
        authorizationService.requireTeacher(currentUser);
        Assessment assessment = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        if (assessment.getStatus() != AssessmentStatus.CLOSED) {
            assessment.setStatus(AssessmentStatus.CLOSED);
            assessmentRepository.save(assessment);
        }
        return assessmentMapper.toTeacherDetailResponse(
                assessment,
                assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(assessmentId));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AssessmentSubmissionSummaryResponse> listSubmissions(
            AuthenticatedUser currentUser,
            Long assessmentId,
            AssessmentAttemptStatus status,
            String studentSearch,
            int page,
            int size) {
        authorizationService.requireTeacher(currentUser);
        authorizationService.getTeacherManagedAssessment(currentUser.instituteId(), currentUser.id(), assessmentId);

        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = assessmentAttemptRepository.findTeacherSubmissions(
                assessmentId,
                currentUser.instituteId(),
                currentUser.id(),
                status,
                normalizeSearch(studentSearch),
                pageable);

        Map<Long, AssessmentResult> resultByAttemptId = mapResultsByAttemptId(
                assessmentResultRepository.findAllByAttempt_IdIn(
                        result.getContent().stream().map(com.example.lms.academic.assessment.entity.AssessmentAttempt::getId).toList()));

        return new PageResponse<>(
                result.getContent().stream()
                        .map(attempt -> assessmentAttemptMapper.toSubmissionSummaryResponse(
                                attempt,
                                resultByAttemptId.get(attempt.getId())))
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
    public AssessmentSubmissionDetailResponse getSubmission(
            AuthenticatedUser currentUser,
            Long assessmentId,
            Long attemptId) {
        authorizationService.requireTeacher(currentUser);
        return buildSubmissionDetail(currentUser, assessmentId, attemptId);
    }

    @Override
    public AssessmentSubmissionDetailResponse evaluateSubmission(
            AuthenticatedUser currentUser,
            Long assessmentId,
            Long attemptId,
            EvaluateAssessmentAttemptRequest request) {
        authorizationService.requireTeacher(currentUser);

        var attempt = authorizationService.getTeacherSubmission(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId,
                attemptId);
        if (attempt.getStatus() == AssessmentAttemptStatus.IN_PROGRESS) {
            throw new com.example.lms.common.exception.BusinessRuleException("In-progress attempts cannot be evaluated");
        }

        List<AssessmentAnswer> answers = assessmentAnswerRepository.findDetailedByAttemptId(attempt.getId());
        manualEvaluationService.applyEvaluations(attempt, answers, request);
        assessmentAnswerRepository.saveAll(answers);
        assessmentResultService.recalculateResult(attempt, answers, currentUser.id());
        assessmentAttemptRepository.save(attempt);

        return buildSubmissionDetail(currentUser, assessmentId, attemptId);
    }

    @Override
    public AssessmentResultReleaseResponse releaseResults(AuthenticatedUser currentUser, Long assessmentId) {
        authorizationService.requireTeacher(currentUser);
        Assessment assessment = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        return assessmentResultService.releaseResults(assessment);
    }

    private AssessmentSubmissionDetailResponse buildSubmissionDetail(
            AuthenticatedUser currentUser,
            Long assessmentId,
            Long attemptId) {
        var attempt = authorizationService.getTeacherSubmission(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId,
                attemptId);
        List<AssessmentQuestion> questions = assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(assessmentId);
        List<AssessmentAnswer> answers = assessmentAnswerRepository.findDetailedByAttemptId(attempt.getId());
        AssessmentResult result = assessmentResultRepository.findByAttempt_Id(attempt.getId()).orElse(null);
        return assessmentAttemptMapper.toSubmissionDetailResponse(attempt, questions, answers, result);
    }

    private void validateTeacherFilters(AuthenticatedUser currentUser, Long courseId, Long batchId) {
        Course course = null;
        if (courseId != null) {
            course = authorizationService.getCourse(currentUser.instituteId(), courseId);
        }
        if (batchId != null) {
            Batch batch = authorizationService.getBatch(currentUser.instituteId(), batchId);
            authorizationService.validateTeacherAssignedToBatch(batchId, currentUser.id(), currentUser.instituteId());
            if (course != null) {
                authorizationService.validateBatchCourseMapping(batch, course);
            }
        }
    }

    private List<AssessmentOption> toOptionEntities(List<com.example.lms.academic.assessment.dto.AssessmentOptionRequest> requests) {
        if (requests == null) {
            return List.of();
        }
        return requests.stream()
                .map(request -> AssessmentOption.builder()
                        .optionText(request.optionText().trim())
                        .correct(Boolean.TRUE.equals(request.isCorrect()))
                        .sortOrder(request.sortOrder())
                        .build())
                .toList();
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

    private String normalizeOptionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String normalizeSearch(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
