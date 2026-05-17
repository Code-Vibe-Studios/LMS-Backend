package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.dto.AssessmentAnalyticsResponse;
import com.example.lms.academic.assessment.dto.AssessmentResultReleaseResponse;
import com.example.lms.academic.assessment.dto.AssessmentResultResponse;
import com.example.lms.academic.assessment.dto.AssessmentSubmissionDetailResponse;
import com.example.lms.academic.assessment.dto.AssessmentSubmissionSummaryResponse;
import com.example.lms.academic.assessment.dto.AssessmentSummaryResponse;
import com.example.lms.academic.assessment.dto.BulkPublishResultsRequest;
import com.example.lms.academic.assessment.dto.CloseAssessmentRequest;
import com.example.lms.academic.assessment.dto.CreateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.dto.CreateAssessmentRequest;
import com.example.lms.academic.assessment.dto.EmailNotificationRequest;
import com.example.lms.academic.assessment.dto.EmailNotificationResponse;
import com.example.lms.academic.assessment.dto.EvaluationAnswerRequest;
import com.example.lms.academic.assessment.dto.EvaluationRequest;
import com.example.lms.academic.assessment.dto.EvaluateAssessmentAttemptRequest;
import com.example.lms.academic.assessment.dto.PageResponse;
import com.example.lms.academic.assessment.dto.PublishAssessmentRequest;
import com.example.lms.academic.assessment.dto.PublishResultRequest;
import com.example.lms.academic.assessment.dto.ReorderAssessmentQuestionsRequest;
import com.example.lms.academic.assessment.dto.SubjectiveAnswerEvaluationRequest;
import com.example.lms.academic.assessment.dto.TeacherAssessmentDetailResponse;
import com.example.lms.academic.assessment.dto.UpdateAssessmentQuestionRequest;
import com.example.lms.academic.assessment.dto.UpdateAssessmentRequest;
import com.example.lms.academic.assessment.email.AssessmentEmailDispatchSummary;
import com.example.lms.academic.assessment.email.AssessmentEmailNotificationService;
import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.entity.AssessmentOption;
import com.example.lms.academic.assessment.entity.AssessmentQuestion;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.assessment.enums.AssessmentEvaluationStatus;
import com.example.lms.academic.assessment.enums.AssessmentResultStatus;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.enums.AssessmentType;
import com.example.lms.academic.assessment.enums.EmailNotificationType;
import com.example.lms.academic.assessment.mapper.AssessmentAttemptMapper;
import com.example.lms.academic.assessment.mapper.AssessmentMapper;
import com.example.lms.academic.assessment.mapper.AssessmentResultMapper;
import com.example.lms.academic.assessment.repository.AssessmentAnswerRepository;
import com.example.lms.academic.assessment.repository.AssessmentAttemptRepository;
import com.example.lms.academic.assessment.repository.AssessmentQuestionRepository;
import com.example.lms.academic.assessment.repository.AssessmentRepository;
import com.example.lms.academic.assessment.repository.AssessmentResultRepository;
import com.example.lms.academic.assessment.specification.AssessmentSpecification;
import com.example.lms.academic.assessment.validator.AssessmentValidator;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.common.exception.BusinessRuleException;
import com.example.lms.common.exception.ConflictException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.common.exception.ValidationException;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.entity.User;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    private final AssessmentResultMapper assessmentResultMapper;
    private final AssessmentValidator assessmentValidator;
    private final AssessmentAuthorizationService authorizationService;
    private final AssessmentManualEvaluationService manualEvaluationService;
    private final AssessmentResultService assessmentResultService;
    private final BatchStudentRepository batchStudentRepository;
    private final AssessmentEmailNotificationService assessmentEmailNotificationService;

    public AssessmentTeacherServiceImpl(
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
            AssessmentManualEvaluationService manualEvaluationService,
            AssessmentResultService assessmentResultService,
            BatchStudentRepository batchStudentRepository,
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
        this.manualEvaluationService = manualEvaluationService;
        this.assessmentResultService = assessmentResultService;
        this.batchStudentRepository = batchStudentRepository;
        this.assessmentEmailNotificationService = assessmentEmailNotificationService;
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
                .shuffleOptions(Boolean.TRUE.equals(request.shuffleOptions()))
                .resultPublishMode(request.resultPublishMode())
                .status(AssessmentStatus.DRAFT)
                .build();

        Assessment savedAssessment = assessmentRepository.save(assessment);
        if (request.questions() != null && !request.questions().isEmpty()) {
            Set<Integer> usedSortOrders = new HashSet<>();
            List<AssessmentQuestion> questions = request.questions().stream()
                    .map(questionRequest -> {
                        assessmentValidator.validateQuestionRequest(questionRequest);
                        if (!usedSortOrders.add(questionRequest.sortOrder())) {
                            throw new ValidationException("Question sort orders must be unique");
                        }
                        AssessmentQuestion question = AssessmentQuestion.builder()
                                .assessment(savedAssessment)
                                .questionText(questionRequest.questionText().trim())
                                .questionType(questionRequest.questionType())
                                .marks(questionRequest.marks())
                                .negativeMarks(questionRequest.negativeMarks() == null ? BigDecimal.ZERO : questionRequest.negativeMarks())
                                .sortOrder(questionRequest.sortOrder())
                                .requiredFlag(questionRequest.requiredFlag() == null || questionRequest.requiredFlag())
                                .answerKeyText(normalizeOptionalText(questionRequest.answerKeyText()))
                                .explanation(normalizeOptionalText(questionRequest.explanation()))
                                .build();
                        question.replaceOptions(toOptionEntities(questionRequest.options()));
                        return question;
                    })
                    .toList();
            assessmentQuestionRepository.saveAll(questions);
        }
        return assessmentMapper.toTeacherDetailResponse(
                savedAssessment,
                assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(savedAssessment.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AssessmentSummaryResponse> listAssessments(
            AuthenticatedUser currentUser,
            Long courseId,
            Long batchId,
            AssessmentStatus status,
            AssessmentType assessmentType,
            Instant fromDate,
            Instant toDate,
            String search,
            int page,
            int size) {
        authorizationService.requireTeacher(currentUser);
        validateTeacherFilters(currentUser, courseId, batchId);

        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        var specification = AssessmentSpecification.teacherAssessmentFilter(
                currentUser.instituteId(),
                currentUser.id(),
                courseId,
                batchId,
                status,
                assessmentType,
                fromDate,
                toDate,
                normalizeSearch(search));
        var result = assessmentRepository.findAll(specification, pageable);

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

        Instant oldStartAt = assessment.getStartAt();
        Instant oldEndAt = assessment.getEndAt();
        Integer oldDuration = assessment.getDurationMinutes();
        Long previousBatchId = assessment.getBatch().getId();

        if (assessment.getStatus() == AssessmentStatus.DRAFT) {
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
            assessment.setShuffleOptions(Boolean.TRUE.equals(request.shuffleOptions()));
            assessment.setResultPublishMode(request.resultPublishMode());
        } else if (assessment.getStatus() == AssessmentStatus.PUBLISHED) {
            validatePublishedUpdateRequest(assessment, request);
            assessment.setDurationMinutes(request.durationMinutes());
            assessment.setStartAt(request.startAt());
            assessment.setEndAt(request.endAt());
            assessment.setAllowLateSubmission(Boolean.TRUE.equals(request.allowLateSubmission()));
        } else {
            throw new BusinessRuleException("Only draft or published assessments can be updated");
        }

        Assessment savedAssessment = assessmentRepository.save(assessment);
        boolean scheduleChanged = !ObjectsEqual(oldStartAt, savedAssessment.getStartAt())
                || !ObjectsEqual(oldEndAt, savedAssessment.getEndAt())
                || !ObjectsEqual(oldDuration, savedAssessment.getDurationMinutes());

        if (assessment.getStatus() == AssessmentStatus.PUBLISHED
                && scheduleChanged
                && Boolean.TRUE.equals(request.notifyStudentsOnScheduleChange())) {
            List<User> students = batchStudentRepository.findStudentsByBatchIdAndInstituteId(
                    previousBatchId,
                    savedAssessment.getInstitute().getId());
            assessmentEmailNotificationService.notifyAssessmentScheduleUpdated(
                    savedAssessment,
                    students,
                    oldStartAt,
                    oldEndAt,
                    oldDuration,
                    request.scheduleChangeEmailMessage());
        }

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
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));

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
        return publishAssessment(currentUser, assessmentId, new PublishAssessmentRequest(true, null));
    }

    @Override
    public TeacherAssessmentDetailResponse publishAssessment(
            AuthenticatedUser currentUser,
            Long assessmentId,
            PublishAssessmentRequest request) {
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

        if (request == null || !Boolean.FALSE.equals(request.notifyStudents())) {
            List<User> students = batchStudentRepository.findStudentsByBatchIdAndInstituteId(
                    savedAssessment.getBatch().getId(),
                    savedAssessment.getInstitute().getId());
            assessmentEmailNotificationService.notifyAssessmentPublished(
                    savedAssessment,
                    students,
                    request == null ? null : request.customEmailMessage());
        }
        return assessmentMapper.toTeacherDetailResponse(savedAssessment, questions);
    }

    @Override
    public TeacherAssessmentDetailResponse closeAssessment(AuthenticatedUser currentUser, Long assessmentId) {
        return closeAssessment(currentUser, assessmentId, new CloseAssessmentRequest(true, null));
    }

    @Override
    public TeacherAssessmentDetailResponse closeAssessment(
            AuthenticatedUser currentUser,
            Long assessmentId,
            CloseAssessmentRequest request) {
        authorizationService.requireTeacher(currentUser);
        Assessment assessment = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        if (assessment.getStatus() != AssessmentStatus.CLOSED) {
            assessment.setStatus(AssessmentStatus.CLOSED);
            assessmentRepository.save(assessment);
        }

        if (request == null || !Boolean.FALSE.equals(request.notifyStudents())) {
            List<User> students = batchStudentRepository.findStudentsByBatchIdAndInstituteId(
                    assessment.getBatch().getId(),
                    assessment.getInstitute().getId());
            assessmentEmailNotificationService.notifyAssessmentClosed(
                    assessment,
                    students,
                    request == null ? null : request.customEmailMessage());
        }

        return assessmentMapper.toTeacherDetailResponse(
                assessment,
                assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(assessmentId));
    }

    @Override
    public TeacherAssessmentDetailResponse archiveAssessment(AuthenticatedUser currentUser, Long assessmentId) {
        authorizationService.requireTeacher(currentUser);
        Assessment assessment = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        assessment.setStatus(AssessmentStatus.ARCHIVED);
        assessmentRepository.save(assessment);
        return assessmentMapper.toTeacherDetailResponse(
                assessment,
                assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(assessmentId));
    }

    @Override
    public TeacherAssessmentDetailResponse duplicateAssessment(AuthenticatedUser currentUser, Long assessmentId) {
        authorizationService.requireTeacher(currentUser);
        Assessment source = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        List<AssessmentQuestion> sourceQuestions = assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(assessmentId);

        Assessment duplicate = Assessment.builder()
                .institute(source.getInstitute())
                .course(source.getCourse())
                .batch(source.getBatch())
                .createdByUser(source.getCreatedByUser())
                .title(source.getTitle() + " (Copy)")
                .description(source.getDescription())
                .instructions(source.getInstructions())
                .type(source.getType())
                .totalMarks(source.getTotalMarks())
                .passMarks(source.getPassMarks())
                .durationMinutes(source.getDurationMinutes())
                .startAt(source.getStartAt())
                .endAt(source.getEndAt())
                .maxAttempts(source.getMaxAttempts())
                .allowLateSubmission(source.isAllowLateSubmission())
                .shuffleQuestions(source.isShuffleQuestions())
                .shuffleOptions(source.isShuffleOptions())
                .resultPublishMode(source.getResultPublishMode())
                .status(AssessmentStatus.DRAFT)
                .build();
        Assessment savedDuplicate = assessmentRepository.save(duplicate);

        List<AssessmentQuestion> duplicatedQuestions = sourceQuestions.stream()
                .map(question -> {
                    AssessmentQuestion duplicateQuestion = AssessmentQuestion.builder()
                            .assessment(savedDuplicate)
                            .questionText(question.getQuestionText())
                            .questionType(question.getQuestionType())
                            .marks(question.getMarks())
                            .negativeMarks(question.getNegativeMarks())
                            .sortOrder(question.getSortOrder())
                            .requiredFlag(question.isRequiredFlag())
                            .answerKeyText(question.getAnswerKeyText())
                            .explanation(question.getExplanation())
                            .build();
                    duplicateQuestion.replaceOptions(question.getOptions().stream()
                            .map(option -> AssessmentOption.builder()
                                    .optionText(option.getOptionText())
                                    .correct(option.isCorrect())
                                    .sortOrder(option.getSortOrder())
                                    .build())
                            .toList());
                    return duplicateQuestion;
                })
                .toList();
        assessmentQuestionRepository.saveAll(duplicatedQuestions);
        return assessmentMapper.toTeacherDetailResponse(savedDuplicate, duplicatedQuestions);
    }

    @Override
    public TeacherAssessmentDetailResponse deleteQuestion(
            AuthenticatedUser currentUser,
            Long assessmentId,
            Long questionId) {
        authorizationService.requireTeacher(currentUser);
        Assessment assessment = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        assessmentValidator.validateDraftEditable(assessment);
        AssessmentQuestion question = assessmentQuestionRepository.findByIdAndAssessment_Id(questionId, assessmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
        assessmentQuestionRepository.delete(question);
        return assessmentMapper.toTeacherDetailResponse(
                assessment,
                assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(assessmentId));
    }

    @Override
    public TeacherAssessmentDetailResponse reorderQuestions(
            AuthenticatedUser currentUser,
            Long assessmentId,
            ReorderAssessmentQuestionsRequest request) {
        authorizationService.requireTeacher(currentUser);
        Assessment assessment = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        assessmentValidator.validateDraftEditable(assessment);

        if (request == null || request.questions() == null || request.questions().isEmpty()) {
            throw new ValidationException("At least one question reorder item is required");
        }

        Set<Long> questionIds = new HashSet<>();
        Set<Integer> sortOrders = new HashSet<>();
        for (var item : request.questions()) {
            if (item == null || item.questionId() == null || item.sortOrder() == null) {
                throw new ValidationException("Question id and sort order are required");
            }
            if (item.sortOrder() <= 0) {
                throw new ValidationException("Sort order must be greater than zero");
            }
            if (!questionIds.add(item.questionId())) {
                throw new ValidationException("Duplicate question ids are not allowed");
            }
            if (!sortOrders.add(item.sortOrder())) {
                throw new ValidationException("Duplicate sort orders are not allowed");
            }
        }

        List<AssessmentQuestion> questions = assessmentQuestionRepository.findAllByAssessment_IdAndIdIn(assessmentId, questionIds);
        if (questions.size() != questionIds.size()) {
            throw new ValidationException("One or more questions do not belong to the assessment");
        }

        Map<Long, Integer> sortOrderByQuestionId = new HashMap<>();
        request.questions().forEach(item -> sortOrderByQuestionId.put(item.questionId(), item.sortOrder()));
        questions.forEach(question -> question.setSortOrder(sortOrderByQuestionId.get(question.getId())));
        assessmentQuestionRepository.saveAll(questions);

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
                        result.getContent().stream().map(AssessmentAttempt::getId).toList()));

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
        AssessmentAttempt attempt = authorizationService.getTeacherSubmission(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId,
                attemptId);
        if (attempt.getStatus() == AssessmentAttemptStatus.IN_PROGRESS) {
            throw new BusinessRuleException("In-progress attempts cannot be evaluated");
        }

        List<AssessmentAnswer> answers = assessmentAnswerRepository.findDetailedByAttemptId(attempt.getId());
        manualEvaluationService.applyEvaluations(attempt, answers, request);
        Instant evaluatedAt = Instant.now();
        User evaluator = authorizationService.getTeacher(currentUser.instituteId(), currentUser.id());
        answers.stream()
                .filter(answer -> answer.getAwardedMarks() != null)
                .forEach(answer -> {
                    answer.setEvaluatedByUser(evaluator);
                    answer.setEvaluatedAt(evaluatedAt);
                });
        assessmentAnswerRepository.saveAll(answers);
        assessmentResultService.recalculateResult(attempt, answers, currentUser.id());
        assessmentAttemptRepository.save(attempt);

        return buildSubmissionDetail(currentUser, assessmentId, attemptId);
    }

    @Override
    @Transactional(readOnly = true)
    public AssessmentSubmissionDetailResponse getSubmissionByAttempt(AuthenticatedUser currentUser, Long attemptId) {
        authorizationService.requireTeacher(currentUser);
        AssessmentAttempt attempt = assessmentAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment submission not found"));
        return buildSubmissionDetail(currentUser, attempt.getAssessment().getId(), attemptId);
    }

    @Override
    public AssessmentSubmissionDetailResponse evaluateSubmissionByAttempt(
            AuthenticatedUser currentUser,
            Long attemptId,
            EvaluationRequest request) {
        authorizationService.requireTeacher(currentUser);
        AssessmentAttempt attempt = assessmentAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment submission not found"));
        EvaluateAssessmentAttemptRequest adaptedRequest = new EvaluateAssessmentAttemptRequest(
                request.answers().stream()
                        .map(this::toSubjectiveEvaluationRequest)
                        .toList());
        return evaluateSubmission(currentUser, attempt.getAssessment().getId(), attemptId, adaptedRequest);
    }

    @Override
    public AssessmentResultReleaseResponse releaseResults(AuthenticatedUser currentUser, Long assessmentId) {
        return bulkPublishResults(currentUser, assessmentId, new BulkPublishResultsRequest(true, null));
    }

    @Override
    public AssessmentResultResponse publishResult(
            AuthenticatedUser currentUser,
            Long attemptId,
            PublishResultRequest request) {
        authorizationService.requireTeacher(currentUser);
        AssessmentAttempt attempt = assessmentAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment submission not found"));
        authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                attempt.getAssessment().getId());
        AssessmentResult publishedResult = assessmentResultService.publishResult(
                attempt,
                currentUser.id(),
                request == null || !Boolean.FALSE.equals(request.notifyStudent()),
                request == null ? null : request.customEmailMessage());
        List<AssessmentAnswer> answers = assessmentAnswerRepository.findDetailedByAttemptId(attemptId);
        return assessmentResultMapper.toStudentResultResponse(attempt.getAssessment(), publishedResult, answers);
    }

    @Override
    public AssessmentResultReleaseResponse bulkPublishResults(
            AuthenticatedUser currentUser,
            Long assessmentId,
            BulkPublishResultsRequest request) {
        authorizationService.requireTeacher(currentUser);
        Assessment assessment = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);
        return assessmentResultService.bulkPublishResults(
                assessment,
                currentUser.id(),
                request == null || !Boolean.FALSE.equals(request.notifyStudents()),
                request == null ? null : request.customEmailMessage());
    }

    @Override
    @Transactional(readOnly = true)
    public AssessmentAnalyticsResponse getTeacherAnalytics(AuthenticatedUser currentUser, Long assessmentId) {
        authorizationService.requireTeacher(currentUser);
        Assessment assessment = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);

        long questionCount = assessmentQuestionRepository.countByAssessment_Id(assessmentId);
        long assignedStudentCount = batchStudentRepository.findStudentsByBatchIdAndInstituteId(
                assessment.getBatch().getId(),
                assessment.getInstitute().getId()).size();
        long attemptedCount = assessmentAttemptRepository.countDistinctStudentsByAssessmentId(assessmentId);
        long submittedCount = assessmentAttemptRepository.countByAssessment_IdAndStatus(assessmentId, AssessmentAttemptStatus.SUBMITTED)
                + assessmentAttemptRepository.countByAssessment_IdAndStatus(assessmentId, AssessmentAttemptStatus.AUTO_SUBMITTED)
                + assessmentAttemptRepository.countByAssessment_IdAndStatus(assessmentId, AssessmentAttemptStatus.AUTO_EVALUATED)
                + assessmentAttemptRepository.countByAssessment_IdAndStatus(assessmentId, AssessmentAttemptStatus.MANUAL_EVALUATION_PENDING)
                + assessmentAttemptRepository.countByAssessment_IdAndStatus(assessmentId, AssessmentAttemptStatus.MANUALLY_EVALUATED)
                + assessmentAttemptRepository.countByAssessment_IdAndStatus(assessmentId, AssessmentAttemptStatus.RESULT_PUBLISHED)
                + assessmentAttemptRepository.countByAssessment_IdAndStatus(assessmentId, AssessmentAttemptStatus.EVALUATED);
        long pendingEvaluationCount = assessmentResultRepository.countByAssessment_IdAndEvaluationStatus(assessmentId, AssessmentEvaluationStatus.PENDING)
                + assessmentResultRepository.countByAssessment_IdAndEvaluationStatus(assessmentId, AssessmentEvaluationStatus.PARTIALLY_EVALUATED);
        long evaluatedCount = assessmentResultRepository.countByAssessment_IdAndEvaluationStatus(assessmentId, AssessmentEvaluationStatus.EVALUATED);
        long passCount = assessmentResultRepository.countByAssessment_IdAndResultStatus(assessmentId, AssessmentResultStatus.PASS);
        long failCount = assessmentResultRepository.countByAssessment_IdAndResultStatus(assessmentId, AssessmentResultStatus.FAIL);
        Object[] scoreSummary = assessmentResultRepository.summarizeScores(assessmentId, AssessmentEvaluationStatus.EVALUATED);
        BigDecimal averageScore = toBigDecimal(scoreSummary[0]);
        BigDecimal highestScore = toBigDecimal(scoreSummary[1]);
        BigDecimal lowestScore = toBigDecimal(scoreSummary[2]);

        BigDecimal passPercentage = attemptedCount == 0
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(passCount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(attemptedCount), 2, RoundingMode.HALF_UP);

        return new AssessmentAnalyticsResponse(
                assessment.getId(),
                assessment.getTitle(),
                assessment.getType(),
                assessment.getStatus(),
                assessment.getCourse().getId(),
                assessment.getCourse().getTitle(),
                assessment.getBatch().getId(),
                assessment.getBatch().getName(),
                assessment.getCreatedByUser().getId(),
                fullName(assessment.getCreatedByUser()),
                questionCount,
                assignedStudentCount,
                attemptedCount,
                submittedCount,
                pendingEvaluationCount,
                evaluatedCount,
                averageScore,
                highestScore,
                lowestScore,
                passCount,
                failCount,
                passPercentage,
                assessment.getStartAt(),
                assessment.getEndAt()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmailNotificationResponse> getEmailNotifications(AuthenticatedUser currentUser, Long assessmentId) {
        authorizationService.requireTeacher(currentUser);
        authorizationService.getTeacherManagedAssessment(currentUser.instituteId(), currentUser.id(), assessmentId);
        return assessmentEmailNotificationService.getNotificationsForAssessment(assessmentId);
    }

    @Override
    public AssessmentEmailDispatchSummary sendReminder(
            AuthenticatedUser currentUser,
            Long assessmentId,
            EmailNotificationRequest request) {
        authorizationService.requireTeacher(currentUser);
        Assessment assessment = authorizationService.getTeacherManagedAssessment(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId);

        List<User> students = batchStudentRepository.findStudentsByBatchIdAndInstituteId(
                assessment.getBatch().getId(),
                assessment.getInstitute().getId());
        if (request != null && Boolean.TRUE.equals(request.notifyOnlyPendingStudents())) {
            List<Long> submittedStudentIds = assessmentAttemptRepository.findSubmittedStudentIdsByAssessmentId(
                    assessmentId,
                    Set.of(
                            AssessmentAttemptStatus.SUBMITTED,
                            AssessmentAttemptStatus.AUTO_SUBMITTED,
                            AssessmentAttemptStatus.EVALUATED,
                            AssessmentAttemptStatus.AUTO_EVALUATED,
                            AssessmentAttemptStatus.MANUAL_EVALUATION_PENDING,
                            AssessmentAttemptStatus.MANUALLY_EVALUATED,
                            AssessmentAttemptStatus.RESULT_PUBLISHED));
            students = students.stream()
                    .filter(student -> !submittedStudentIds.contains(student.getId()))
                    .toList();
        }

        boolean beforeStart = assessment.getStartAt() != null && assessment.getStartAt().isAfter(Instant.now());
        EmailNotificationType notificationType = request == null || request.notificationType() == null
                ? EmailNotificationType.ASSESSMENT_REMINDER
                : request.notificationType();
        if (notificationType != EmailNotificationType.ASSESSMENT_REMINDER) {
            throw new ValidationException("Only ASSESSMENT_REMINDER is supported for this endpoint");
        }

        return assessmentEmailNotificationService.notifyReminder(
                assessment,
                students,
                beforeStart,
                request == null ? null : request.customEmailMessage(),
                true);
    }

    private AssessmentSubmissionDetailResponse buildSubmissionDetail(
            AuthenticatedUser currentUser,
            Long assessmentId,
            Long attemptId) {
        AssessmentAttempt attempt = authorizationService.getTeacherSubmission(
                currentUser.instituteId(),
                currentUser.id(),
                assessmentId,
                attemptId);
        List<AssessmentQuestion> questions = assessmentQuestionRepository.findAllByAssessment_IdOrderBySortOrderAscIdAsc(assessmentId);
        List<AssessmentAnswer> answers = assessmentAnswerRepository.findDetailedByAttemptId(attempt.getId());
        AssessmentResult result = assessmentResultRepository.findByAttempt_Id(attempt.getId()).orElse(null);
        return assessmentAttemptMapper.toSubmissionDetailResponse(attempt, questions, answers, result);
    }

    private SubjectiveAnswerEvaluationRequest toSubjectiveEvaluationRequest(EvaluationAnswerRequest request) {
        return new SubjectiveAnswerEvaluationRequest(
                request.answerId(),
                request.marksAwarded(),
                request.teacherFeedback());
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

    private void validatePublishedUpdateRequest(Assessment assessment, UpdateAssessmentRequest request) {
        if (!assessment.getCourse().getId().equals(request.courseId())
                || !assessment.getBatch().getId().equals(request.batchId())
                || !assessment.getTitle().equals(request.title().trim())
                || !ObjectsEqual(normalizeOptionalText(assessment.getDescription()), normalizeOptionalText(request.description()))
                || !ObjectsEqual(normalizeOptionalText(assessment.getInstructions()), normalizeOptionalText(request.instructions()))
                || assessment.getType() != request.type()
                || assessment.getTotalMarks().compareTo(request.totalMarks()) != 0
                || assessment.getPassMarks().compareTo(request.passMarks()) != 0
                || !assessment.getMaxAttempts().equals(request.maxAttempts())
                || assessment.isShuffleQuestions() != Boolean.TRUE.equals(request.shuffleQuestions())
                || assessment.isShuffleOptions() != Boolean.TRUE.equals(request.shuffleOptions())
                || assessment.getResultPublishMode() != request.resultPublishMode()) {
            throw new BusinessRuleException(
                    "Published assessments only allow schedule, duration, and late-submission changes");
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

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(value.toString()).setScale(2, RoundingMode.HALF_UP);
    }

    private String fullName(User user) {
        if (user == null) {
            return "Not available";
        }
        String name = ((user.getFirstName() == null ? "" : user.getFirstName())
                + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return StringUtils.hasText(name) ? name : "Not available";
    }

    private String normalizeOptionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String normalizeSearch(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private boolean ObjectsEqual(Object first, Object second) {
        if (first == null) {
            return second == null;
        }
        return first.equals(second);
    }
}
