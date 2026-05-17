package com.example.lms.academic.assessment.repository;

import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import java.util.Optional;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentRepository extends JpaRepository<Assessment, Long>, JpaSpecificationExecutor<Assessment> {

    @EntityGraph(attributePaths = {"institute", "course", "batch", "createdByUser"})
    Optional<Assessment> findByIdAndInstitute_Id(Long id, Long instituteId);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "createdByUser"})
    @Query(
            value = """
                    select a
                    from Assessment a
                    join fetch a.course c
                    join fetch a.batch b
                    join fetch a.createdByUser createdBy
                    where a.institute.id = :instituteId
                      and createdBy.id = :teacherId
                      and exists (
                            select bt.id
                            from BatchTeacher bt
                            where bt.batch.id = b.id
                              and bt.batch.institute.id = :instituteId
                              and bt.teacher.id = :teacherId
                      )
                      and (:courseId is null or c.id = :courseId)
                      and (:batchId is null or b.id = :batchId)
                      and (:status is null or a.status = :status)
                      and (:titleSearch is null or lower(a.title) like lower(concat('%', :titleSearch, '%')))
                    order by a.createdAt desc, a.id desc
                    """,
            countQuery = """
                    select count(a.id)
                    from Assessment a
                    where a.institute.id = :instituteId
                      and a.createdByUser.id = :teacherId
                      and exists (
                            select bt.id
                            from BatchTeacher bt
                            where bt.batch.id = a.batch.id
                              and bt.batch.institute.id = :instituteId
                              and bt.teacher.id = :teacherId
                      )
                      and (:courseId is null or a.course.id = :courseId)
                      and (:batchId is null or a.batch.id = :batchId)
                      and (:status is null or a.status = :status)
                      and (:titleSearch is null or lower(a.title) like lower(concat('%', :titleSearch, '%')))
                    """)
    Page<Assessment> findTeacherAssessments(
            @Param("instituteId") Long instituteId,
            @Param("teacherId") Long teacherId,
            @Param("courseId") Long courseId,
            @Param("batchId") Long batchId,
            @Param("status") AssessmentStatus status,
            @Param("titleSearch") String titleSearch,
            Pageable pageable);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "createdByUser"})
    @Query("""
            select a
            from Assessment a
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
            """)
    Optional<Assessment> findTeacherManagedAssessmentById(
            @Param("assessmentId") Long assessmentId,
            @Param("instituteId") Long instituteId,
            @Param("teacherId") Long teacherId);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "createdByUser"})
    @Query(
            value = """
                    select a
                    from Assessment a
                    join fetch a.course c
                    join fetch a.batch b
                    join fetch a.createdByUser createdBy
                    where a.institute.id = :instituteId
                      and a.status = :publishedStatus
                      and exists (
                            select bs.id
                            from BatchStudent bs
                            where bs.batch.id = b.id
                              and bs.batch.institute.id = :instituteId
                              and bs.student.id = :studentId
                      )
                      and (:courseId is null or c.id = :courseId)
                      and (:batchId is null or b.id = :batchId)
                      and (:titleSearch is null or lower(a.title) like lower(concat('%', :titleSearch, '%')))
                    order by a.startAt desc, a.id desc
                    """,
            countQuery = """
                    select count(a.id)
                    from Assessment a
                    where a.institute.id = :instituteId
                      and a.status = :publishedStatus
                      and exists (
                            select bs.id
                            from BatchStudent bs
                            where bs.batch.id = a.batch.id
                              and bs.batch.institute.id = :instituteId
                              and bs.student.id = :studentId
                      )
                      and (:courseId is null or a.course.id = :courseId)
                      and (:batchId is null or a.batch.id = :batchId)
                      and (:titleSearch is null or lower(a.title) like lower(concat('%', :titleSearch, '%')))
                    """)
    Page<Assessment> findStudentVisibleAssessments(
            @Param("instituteId") Long instituteId,
            @Param("studentId") Long studentId,
            @Param("courseId") Long courseId,
            @Param("batchId") Long batchId,
            @Param("titleSearch") String titleSearch,
            @Param("publishedStatus") AssessmentStatus publishedStatus,
            Pageable pageable);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "createdByUser"})
    @Query("""
            select a
            from Assessment a
            where a.id = :assessmentId
              and a.institute.id = :instituteId
              and a.status = :publishedStatus
              and exists (
                    select bs.id
                    from BatchStudent bs
                    where bs.batch.id = a.batch.id
                      and bs.batch.institute.id = :instituteId
                      and bs.student.id = :studentId
              )
            """)
    Optional<Assessment> findStudentVisibleAssessmentById(
            @Param("assessmentId") Long assessmentId,
            @Param("instituteId") Long instituteId,
            @Param("studentId") Long studentId,
            @Param("publishedStatus") AssessmentStatus publishedStatus);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "createdByUser"})
    @Query(
            value = """
                    select a
                    from Assessment a
                    join fetch a.course c
                    join fetch a.batch b
                    join fetch a.createdByUser createdBy
                    where a.institute.id = :instituteId
                      and (:courseId is null or c.id = :courseId)
                      and (:batchId is null or b.id = :batchId)
                      and (:teacherId is null or createdBy.id = :teacherId)
                      and (:status is null or a.status = :status)
                      and (:titleSearch is null or lower(a.title) like lower(concat('%', :titleSearch, '%')))
                    order by a.createdAt desc, a.id desc
                    """,
            countQuery = """
                    select count(a.id)
                    from Assessment a
                    where a.institute.id = :instituteId
                      and (:courseId is null or a.course.id = :courseId)
                      and (:batchId is null or a.batch.id = :batchId)
                      and (:teacherId is null or a.createdByUser.id = :teacherId)
                      and (:status is null or a.status = :status)
                      and (:titleSearch is null or lower(a.title) like lower(concat('%', :titleSearch, '%')))
                    """)
    Page<Assessment> findInstituteAssessments(
            @Param("instituteId") Long instituteId,
            @Param("courseId") Long courseId,
            @Param("batchId") Long batchId,
            @Param("teacherId") Long teacherId,
            @Param("status") AssessmentStatus status,
            @Param("titleSearch") String titleSearch,
            Pageable pageable);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "createdByUser"})
    @Query("""
            select a
            from Assessment a
            where a.status = :publishedStatus
              and a.startAt > :fromTime
              and a.startAt <= :toTime
            order by a.startAt asc, a.id asc
            """)
    List<Assessment> findPublishedStartingBetween(
            @Param("publishedStatus") AssessmentStatus publishedStatus,
            @Param("fromTime") java.time.Instant fromTime,
            @Param("toTime") java.time.Instant toTime);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "createdByUser"})
    @Query("""
            select a
            from Assessment a
            where a.status = :publishedStatus
              and a.endAt > :fromTime
              and a.endAt <= :toTime
            order by a.endAt asc, a.id asc
            """)
    List<Assessment> findPublishedEndingBetween(
            @Param("publishedStatus") AssessmentStatus publishedStatus,
            @Param("fromTime") java.time.Instant fromTime,
            @Param("toTime") java.time.Instant toTime);
}
