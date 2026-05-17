package com.example.lms.academic.assessment.repository;

import com.example.lms.academic.assessment.entity.AssessmentResult;
import com.example.lms.academic.assessment.enums.AssessmentEvaluationStatus;
import com.example.lms.academic.assessment.enums.AssessmentResultStatus;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentResultRepository extends JpaRepository<AssessmentResult, Long> {

    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.course",
            "assessment.batch",
            "assessment.createdByUser",
            "attempt",
            "student",
            "evaluatedBy"
    })
    Optional<AssessmentResult> findByAttempt_Id(Long attemptId);

    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.course",
            "assessment.batch",
            "assessment.createdByUser",
            "attempt",
            "student",
            "evaluatedBy",
            "publishedByUser"
    })
    Optional<AssessmentResult> findByAttempt_IdAndAssessment_Id(Long attemptId, Long assessmentId);

    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.course",
            "assessment.batch",
            "assessment.createdByUser",
            "attempt",
            "student",
            "evaluatedBy"
    })
    Optional<AssessmentResult> findTopByAssessment_IdAndStudent_IdOrderByAttempt_AttemptNumberDesc(Long assessmentId, Long studentId);

    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.course",
            "assessment.batch",
            "assessment.createdByUser",
            "attempt",
            "student",
            "evaluatedBy"
    })
    List<AssessmentResult> findAllByAttempt_IdIn(Collection<Long> attemptIds);

    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.course",
            "assessment.batch",
            "assessment.createdByUser",
            "attempt",
            "student",
            "evaluatedBy"
    })
    List<AssessmentResult> findAllByAssessment_IdAndPublishedAtIsNull(Long assessmentId);

    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.course",
            "assessment.batch",
            "assessment.createdByUser",
            "attempt",
            "student",
            "evaluatedBy",
            "publishedByUser"
    })
    List<AssessmentResult> findAllByAssessment_IdAndPublishedFalse(Long assessmentId);

    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.course",
            "assessment.batch",
            "assessment.createdByUser",
            "attempt",
            "student",
            "evaluatedBy",
            "publishedByUser"
    })
    List<AssessmentResult> findAllByAssessment_IdAndEvaluationStatus(Long assessmentId, AssessmentEvaluationStatus evaluationStatus);

    long countByAssessment_Id(Long assessmentId);

    long countByAssessment_IdAndPublishedAtIsNotNull(Long assessmentId);

    long countByAssessment_IdAndEvaluationStatus(Long assessmentId, AssessmentEvaluationStatus evaluationStatus);

    long countByAssessment_IdAndResultStatus(Long assessmentId, AssessmentResultStatus resultStatus);

    @Query(
            value = """
                    select ar
                    from AssessmentResult ar
                    join fetch ar.assessment a
                    join fetch a.course
                    join fetch a.batch
                    join fetch a.createdByUser teacher
                    join fetch ar.attempt
                    join fetch ar.student
                    left join fetch ar.evaluatedBy
                    where a.institute.id = :instituteId
                      and (:courseId is null or a.course.id = :courseId)
                      and (:batchId is null or a.batch.id = :batchId)
                      and (:teacherId is null or teacher.id = :teacherId)
                      and (:status is null or a.status = :status)
                      and (:resultStatus is null or ar.resultStatus = :resultStatus)
                      and (:evaluationStatus is null or ar.evaluationStatus = :evaluationStatus)
                    order by coalesce(ar.publishedAt, ar.updatedAt) desc, ar.id desc
                    """,
            countQuery = """
                    select count(ar.id)
                    from AssessmentResult ar
                    where ar.assessment.institute.id = :instituteId
                      and (:courseId is null or ar.assessment.course.id = :courseId)
                      and (:batchId is null or ar.assessment.batch.id = :batchId)
                      and (:teacherId is null or ar.assessment.createdByUser.id = :teacherId)
                      and (:status is null or ar.assessment.status = :status)
                      and (:resultStatus is null or ar.resultStatus = :resultStatus)
                      and (:evaluationStatus is null or ar.evaluationStatus = :evaluationStatus)
                    """)
    Page<AssessmentResult> findInstituteResults(
            @Param("instituteId") Long instituteId,
            @Param("courseId") Long courseId,
            @Param("batchId") Long batchId,
            @Param("teacherId") Long teacherId,
            @Param("status") AssessmentStatus status,
            @Param("resultStatus") AssessmentResultStatus resultStatus,
            @Param("evaluationStatus") AssessmentEvaluationStatus evaluationStatus,
            Pageable pageable);

    @Query("""
            select ar.assessment.id, count(ar.id)
            from AssessmentResult ar
            where ar.assessment.id in :assessmentIds
            group by ar.assessment.id
            """)
    List<Object[]> countByAssessmentIds(@Param("assessmentIds") Collection<Long> assessmentIds);

    @Query("""
            select ar.assessment.id, count(ar.id)
            from AssessmentResult ar
            where ar.assessment.id in :assessmentIds
              and ar.evaluationStatus = :evaluationStatus
            group by ar.assessment.id
            """)
    List<Object[]> countByAssessmentIdsAndEvaluationStatus(
            @Param("assessmentIds") Collection<Long> assessmentIds,
            @Param("evaluationStatus") AssessmentEvaluationStatus evaluationStatus);

    @Query("""
            select ar.assessment.id, count(ar.id)
            from AssessmentResult ar
            where ar.assessment.id in :assessmentIds
              and ar.resultStatus = :resultStatus
            group by ar.assessment.id
            """)
    List<Object[]> countByAssessmentIdsAndResultStatus(
            @Param("assessmentIds") Collection<Long> assessmentIds,
            @Param("resultStatus") AssessmentResultStatus resultStatus);

    @Query("""
            select avg(ar.obtainedMarks), max(ar.obtainedMarks), min(ar.obtainedMarks)
            from AssessmentResult ar
            where ar.assessment.id = :assessmentId
              and ar.evaluationStatus = :evaluationStatus
            """)
    Object[] summarizeScores(
            @Param("assessmentId") Long assessmentId,
            @Param("evaluationStatus") AssessmentEvaluationStatus evaluationStatus);
}
