package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.dto.AssessmentAnalyticsResponse;
import com.example.lms.academic.assessment.dto.InstituteAssessmentOverviewItemResponse;
import com.example.lms.academic.assessment.dto.InstituteAssessmentResultItemResponse;
import com.example.lms.academic.assessment.dto.PageResponse;
import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.assessment.enums.AssessmentEvaluationStatus;
import com.example.lms.academic.assessment.enums.AssessmentResultStatus;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.mapper.AssessmentResultMapper;
import com.example.lms.academic.assessment.repository.AssessmentAttemptRepository;
import com.example.lms.academic.assessment.repository.AssessmentQuestionRepository;
import com.example.lms.academic.assessment.repository.AssessmentRepository;
import com.example.lms.academic.assessment.repository.AssessmentResultRepository;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.security.service.AuthenticatedUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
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
public class AssessmentInstituteAdminServiceImpl implements AssessmentInstituteAdminService {

    private final AssessmentRepository assessmentRepository;
    private final AssessmentQuestionRepository assessmentQuestionRepository;
    private final AssessmentAttemptRepository assessmentAttemptRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final BatchStudentRepository batchStudentRepository;
    private final AssessmentAuthorizationService authorizationService;
    private final AssessmentResultMapper assessmentResultMapper;

    public AssessmentInstituteAdminServiceImpl(
            AssessmentRepository assessmentRepository,
            AssessmentQuestionRepository assessmentQuestionRepository,
            AssessmentAttemptRepository assessmentAttemptRepository,
            AssessmentResultRepository assessmentResultRepository,
            BatchStudentRepository batchStudentRepository,
            AssessmentAuthorizationService authorizationService,
            AssessmentResultMapper assessmentResultMapper) {
        this.assessmentRepository = assessmentRepository;
        this.assessmentQuestionRepository = assessmentQuestionRepository;
        this.assessmentAttemptRepository = assessmentAttemptRepository;
        this.assessmentResultRepository = assessmentResultRepository;
        this.batchStudentRepository = batchStudentRepository;
        this.authorizationService = authorizationService;
        this.assessmentResultMapper = assessmentResultMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InstituteAssessmentOverviewItemResponse> getOverview(
            AuthenticatedUser currentUser,
            Long courseId,
            Long batchId,
            Long teacherId,
            AssessmentStatus status,
            String title,
            int page,
            int size) {
        authorizationService.requireInstituteAdmin(currentUser);
        validateInstituteFilters(currentUser, courseId, batchId, teacherId);

        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = assessmentRepository.findInstituteAssessments(
                currentUser.instituteId(),
                courseId,
                batchId,
                teacherId,
                status,
                normalizeSearch(title),
                pageable);

        List<Long> assessmentIds = result.getContent().stream().map(Assessment::getId).toList();
        Map<Long, Long> questionCountByAssessmentId = countMap(assessmentQuestionRepository.countByAssessmentIds(assessmentIds));
        Map<Long, Long> submissionCountByAssessmentId = countMap(assessmentAttemptRepository.countByAssessmentIdsAndStatusIn(
                assessmentIds,
                List.of(
                        AssessmentAttemptStatus.SUBMITTED,
                        AssessmentAttemptStatus.AUTO_SUBMITTED,
                        AssessmentAttemptStatus.EVALUATED,
                        AssessmentAttemptStatus.AUTO_EVALUATED,
                        AssessmentAttemptStatus.MANUAL_EVALUATION_PENDING,
                        AssessmentAttemptStatus.MANUALLY_EVALUATED,
                        AssessmentAttemptStatus.RESULT_PUBLISHED)));
        Map<Long, Long> evaluatedCountByAssessmentId = countMap(assessmentResultRepository.countByAssessmentIdsAndEvaluationStatus(
                assessmentIds,
                AssessmentEvaluationStatus.EVALUATED));
        Map<Long, Long> pendingCountByAssessmentId = sumMaps(
                countMap(assessmentResultRepository.countByAssessmentIdsAndEvaluationStatus(assessmentIds, AssessmentEvaluationStatus.PENDING)),
                countMap(assessmentResultRepository.countByAssessmentIdsAndEvaluationStatus(assessmentIds, AssessmentEvaluationStatus.PARTIALLY_EVALUATED)));
        Map<Long, Long> passCountByAssessmentId = countMap(assessmentResultRepository.countByAssessmentIdsAndResultStatus(
                assessmentIds,
                AssessmentResultStatus.PASS));
        Map<Long, Long> failCountByAssessmentId = countMap(assessmentResultRepository.countByAssessmentIdsAndResultStatus(
                assessmentIds,
                AssessmentResultStatus.FAIL));

        return new PageResponse<>(
                result.getContent().stream()
                        .map(assessment -> assessmentResultMapper.toOverviewItemResponse(
                                assessment,
                                questionCountByAssessmentId.getOrDefault(assessment.getId(), 0L),
                                submissionCountByAssessmentId.getOrDefault(assessment.getId(), 0L),
                                evaluatedCountByAssessmentId.getOrDefault(assessment.getId(), 0L),
                                pendingCountByAssessmentId.getOrDefault(assessment.getId(), 0L),
                                passCountByAssessmentId.getOrDefault(assessment.getId(), 0L),
                                failCountByAssessmentId.getOrDefault(assessment.getId(), 0L)))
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
    public PageResponse<InstituteAssessmentResultItemResponse> getResults(
            AuthenticatedUser currentUser,
            Long courseId,
            Long batchId,
            Long teacherId,
            AssessmentStatus status,
            AssessmentResultStatus resultStatus,
            AssessmentEvaluationStatus evaluationStatus,
            int page,
            int size) {
        authorizationService.requireInstituteAdmin(currentUser);
        validateInstituteFilters(currentUser, courseId, batchId, teacherId);

        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"));
        var result = assessmentResultRepository.findInstituteResults(
                currentUser.instituteId(),
                courseId,
                batchId,
                teacherId,
                status,
                resultStatus,
                evaluationStatus,
                pageable);

        return new PageResponse<>(
                result.getContent().stream()
                        .map(assessmentResultMapper::toInstituteResultItemResponse)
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
    public AssessmentAnalyticsResponse getAnalytics(AuthenticatedUser currentUser, Long assessmentId) {
        authorizationService.requireInstituteAdmin(currentUser);
        Assessment assessment = authorizationService.getInstituteAssessment(currentUser.instituteId(), assessmentId);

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
        long evaluatedCount = assessmentResultRepository.countByAssessment_IdAndEvaluationStatus(assessmentId, AssessmentEvaluationStatus.EVALUATED);
        long pendingEvaluationCount = assessmentResultRepository.countByAssessment_IdAndEvaluationStatus(assessmentId, AssessmentEvaluationStatus.PENDING)
                + assessmentResultRepository.countByAssessment_IdAndEvaluationStatus(assessmentId, AssessmentEvaluationStatus.PARTIALLY_EVALUATED);
        long passCount = assessmentResultRepository.countByAssessment_IdAndResultStatus(assessmentId, AssessmentResultStatus.PASS);
        long failCount = assessmentResultRepository.countByAssessment_IdAndResultStatus(assessmentId, AssessmentResultStatus.FAIL);

        Object[] scoreSummary = assessmentResultRepository.summarizeScores(assessmentId, AssessmentEvaluationStatus.EVALUATED);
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
                fullName(assessment.getCreatedByUser().getFirstName(), assessment.getCreatedByUser().getLastName()),
                questionCount,
                assignedStudentCount,
                attemptedCount,
                submittedCount,
                pendingEvaluationCount,
                evaluatedCount,
                toBigDecimal(scoreSummary[0]),
                toBigDecimal(scoreSummary[1]),
                toBigDecimal(scoreSummary[2]),
                passCount,
                failCount,
                passPercentage,
                assessment.getStartAt(),
                assessment.getEndAt()
        );
    }

    private void validateInstituteFilters(
            AuthenticatedUser currentUser,
            Long courseId,
            Long batchId,
            Long teacherId) {
        Course course = null;
        if (courseId != null) {
            course = authorizationService.getCourse(currentUser.instituteId(), courseId);
        }
        if (batchId != null) {
            Batch batch = authorizationService.getBatch(currentUser.instituteId(), batchId);
            if (course != null) {
                authorizationService.validateBatchCourseMapping(batch, course);
            }
        }
        if (teacherId != null) {
            authorizationService.getTeacher(currentUser.instituteId(), teacherId);
        }
    }

    private Map<Long, Long> countMap(List<Object[]> rows) {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : rows) {
            counts.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return counts;
    }

    private Map<Long, Long> sumMaps(Map<Long, Long> first, Map<Long, Long> second) {
        Map<Long, Long> merged = new HashMap<>(first);
        second.forEach((key, value) -> merged.merge(key, value, Long::sum));
        return merged;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return null;
        }
        return new BigDecimal(value.toString()).setScale(2, RoundingMode.HALF_UP);
    }

    private String fullName(String firstName, String lastName) {
        return (firstName + " " + lastName).trim();
    }

    private String normalizeSearch(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
