package com.example.lms.academic.assessment.repository;

import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentAttemptRepository extends JpaRepository<AssessmentAttempt, Long> {

    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.course",
            "assessment.batch",
            "assessment.createdByUser",
            "student",
            "batch"
    })
    Optional<AssessmentAttempt> findById(Long id);

    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.course",
            "assessment.batch",
            "assessment.createdByUser",
            "student",
            "batch"
    })
    Optional<AssessmentAttempt> findByIdAndAssessment_Id(Long id, Long assessmentId);

    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.course",
            "assessment.batch",
            "assessment.createdByUser",
            "student",
            "batch"
    })
    Optional<AssessmentAttempt> findByIdAndAssessment_IdAndStudent_Id(Long id, Long assessmentId, Long studentId);

    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.course",
            "assessment.batch",
            "assessment.createdByUser",
            "student",
            "batch"
    })
    Optional<AssessmentAttempt> findTopByAssessment_IdAndStudent_IdAndStatusOrderByAttemptNumberDesc(
            Long assessmentId,
            Long studentId,
            AssessmentAttemptStatus status);

    @EntityGraph(attributePaths = {
            "assessment",
            "assessment.course",
            "assessment.batch",
            "assessment.createdByUser",
            "student",
            "batch"
    })
    Optional<AssessmentAttempt> findTopByAssessment_IdAndStudent_IdOrderByAttemptNumberDesc(Long assessmentId, Long studentId);

    long countByAssessment_IdAndStudent_Id(Long assessmentId, Long studentId);

    long countByAssessment_Id(Long assessmentId);

    long countByAssessment_IdAndStatus(Long assessmentId, AssessmentAttemptStatus status);

    @Query("""
            select count(distinct at.student.id)
            from AssessmentAttempt at
            where at.assessment.id = :assessmentId
            """)
    long countDistinctStudentsByAssessmentId(@Param("assessmentId") Long assessmentId);

    @Query("""
            select at.assessment.id, count(at.id)
            from AssessmentAttempt at
            where at.assessment.id in :assessmentIds
            group by at.assessment.id
            """)
    List<Object[]> countByAssessmentIds(@Param("assessmentIds") Collection<Long> assessmentIds);

    @Query("""
            select at.assessment.id, count(at.id)
            from AssessmentAttempt at
            where at.assessment.id in :assessmentIds
              and at.status in :statuses
            group by at.assessment.id
            """)
    List<Object[]> countByAssessmentIdsAndStatusIn(
            @Param("assessmentIds") Collection<Long> assessmentIds,
            @Param("statuses") Collection<AssessmentAttemptStatus> statuses);

    @Query("""
            select distinct at
            from AssessmentAttempt at
            join fetch at.assessment a
            join fetch a.course
            join fetch a.batch
            join fetch a.createdByUser
            join fetch at.student
            join fetch at.batch
            where at.student.id = :studentId
              and a.id in :assessmentIds
            order by a.id asc, at.attemptNumber desc
            """)
    List<AssessmentAttempt> findStudentAttemptsForAssessmentIds(
            @Param("studentId") Long studentId,
            @Param("assessmentIds") Collection<Long> assessmentIds);

    @Query("""
            select distinct at.student.id
            from AssessmentAttempt at
            where at.assessment.id = :assessmentId
              and at.status in :statuses
            """)
    List<Long> findSubmittedStudentIdsByAssessmentId(
            @Param("assessmentId") Long assessmentId,
            @Param("statuses") Collection<AssessmentAttemptStatus> statuses);

    boolean existsByAssessment_IdAndStudent_IdAndStatus(Long assessmentId, Long studentId, AssessmentAttemptStatus status);

    @Query(
            value = """
                    select at
                    from AssessmentAttempt at
                    join fetch at.assessment a
                    join fetch a.course
                    join fetch a.batch
                    join fetch a.createdByUser
                    join fetch at.student s
                    join fetch at.batch
                    where a.id = :assessmentId
                      and a.institute.id = :instituteId
                      and a.createdByUser.id = :teacherId
                      and exists (
                            select bt.id
                            from BatchTeacher bt
                            where bt.batch.id = a.batch.id
                              and bt.batch.institute.id = :instituteId
                              and bt.teacher.id = :teacherId
                      )
                      and (:status is null or at.status = :status)
                      and (:studentSearch is null or lower(concat(s.firstName, ' ', s.lastName)) like lower(concat('%', :studentSearch, '%')))
                    order by at.createdAt desc, at.id desc
                    """,
            countQuery = """
                    select count(at.id)
                    from AssessmentAttempt at
                    where at.assessment.id = :assessmentId
                      and at.assessment.institute.id = :instituteId
                      and at.assessment.createdByUser.id = :teacherId
                      and exists (
                            select bt.id
                            from BatchTeacher bt
                            where bt.batch.id = at.assessment.batch.id
                              and bt.batch.institute.id = :instituteId
                              and bt.teacher.id = :teacherId
                      )
                      and (:status is null or at.status = :status)
                      and (:studentSearch is null or lower(concat(at.student.firstName, ' ', at.student.lastName)) like lower(concat('%', :studentSearch, '%')))
                    """)
    Page<AssessmentAttempt> findTeacherSubmissions(
            @Param("assessmentId") Long assessmentId,
            @Param("instituteId") Long instituteId,
            @Param("teacherId") Long teacherId,
            @Param("status") AssessmentAttemptStatus status,
            @Param("studentSearch") String studentSearch,
            Pageable pageable);
}
