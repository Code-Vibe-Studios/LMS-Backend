package com.example.lms.academic.content.repository;

import com.example.lms.academic.content.entity.CourseContent;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseContentRepository extends JpaRepository<CourseContent, Long>, JpaSpecificationExecutor<CourseContent> {

    @Override
    @EntityGraph(attributePaths = {"institute", "course", "batch", "uploadedByUser"})
    Page<CourseContent> findAll(Specification<CourseContent> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "uploadedByUser"})
    Optional<CourseContent> findByIdAndDeletedFalse(Long id);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "uploadedByUser"})
    List<CourseContent> findAllByIdInAndDeletedFalse(Collection<Long> ids);

    boolean existsByIdAndBatch_IdAndDeletedFalse(Long id, Long batchId);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "uploadedByUser"})
    @Query(
            value = """
                    select cc
                    from CourseContent cc
                    where cc.institute.id = :instituteId
                      and cc.deleted = false
                      and (cc.uploadCompleted = true or cc.contentType = :nonUploadContentType)
                      and exists (
                            select bt.id
                            from BatchTeacher bt
                            where bt.batch.id = cc.batch.id
                              and bt.batch.institute.id = :instituteId
                              and bt.teacher.id = :teacherId
                      )
                      and (:batchId is null or cc.batch.id = :batchId)
                      and (:courseId is null or cc.course.id = :courseId)
                      and (:status is null or cc.status = :status)
                      and (:contentType is null or cc.contentType = :contentType)
                      and (:uploadedBy is null or cc.uploadedByUser.id = :uploadedBy)
                      and (:titleSearch is null or lower(cc.title) like lower(concat('%', :titleSearch, '%')))
                    """,
            countQuery = """
                    select count(cc.id)
                    from CourseContent cc
                    where cc.institute.id = :instituteId
                      and cc.deleted = false
                      and (cc.uploadCompleted = true or cc.contentType = :nonUploadContentType)
                      and exists (
                            select bt.id
                            from BatchTeacher bt
                            where bt.batch.id = cc.batch.id
                              and bt.batch.institute.id = :instituteId
                              and bt.teacher.id = :teacherId
                      )
                      and (:batchId is null or cc.batch.id = :batchId)
                      and (:courseId is null or cc.course.id = :courseId)
                      and (:status is null or cc.status = :status)
                      and (:contentType is null or cc.contentType = :contentType)
                      and (:uploadedBy is null or cc.uploadedByUser.id = :uploadedBy)
                      and (:titleSearch is null or lower(cc.title) like lower(concat('%', :titleSearch, '%')))
                    """)
    Page<CourseContent> findTeacherVisibleContent(
            @Param("instituteId") Long instituteId,
            @Param("teacherId") Long teacherId,
            @Param("batchId") Long batchId,
            @Param("courseId") Long courseId,
            @Param("status") CourseContentStatus status,
            @Param("contentType") CourseContentType contentType,
            @Param("uploadedBy") Long uploadedBy,
            @Param("titleSearch") String titleSearch,
            @Param("nonUploadContentType") CourseContentType nonUploadContentType,
            Pageable pageable);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "uploadedByUser"})
    @Query("""
            select cc
            from CourseContent cc
            where cc.id = :contentId
              and cc.institute.id = :instituteId
              and cc.deleted = false
              and exists (
                    select bt.id
                    from BatchTeacher bt
                    where bt.batch.id = cc.batch.id
                      and bt.batch.institute.id = :instituteId
                      and bt.teacher.id = :teacherId
              )
            """)
    Optional<CourseContent> findTeacherManagedContentById(
            @Param("contentId") Long contentId,
            @Param("instituteId") Long instituteId,
            @Param("teacherId") Long teacherId);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "uploadedByUser"})
    @Query("""
            select cc
            from CourseContent cc
            where cc.id = :contentId
              and cc.institute.id = :instituteId
              and cc.deleted = false
              and (cc.uploadCompleted = true or cc.contentType = :nonUploadContentType)
              and exists (
                    select bt.id
                    from BatchTeacher bt
                    where bt.batch.id = cc.batch.id
                      and bt.batch.institute.id = :instituteId
                      and bt.teacher.id = :teacherId
              )
            """)
    Optional<CourseContent> findTeacherVisibleContentById(
            @Param("contentId") Long contentId,
            @Param("instituteId") Long instituteId,
            @Param("teacherId") Long teacherId,
            @Param("nonUploadContentType") CourseContentType nonUploadContentType);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "uploadedByUser"})
    @Query(
            value = """
                    select cc
                    from CourseContent cc
                    where cc.institute.id = :instituteId
                      and cc.deleted = false
                      and cc.status = :publishedStatus
                      and (cc.uploadCompleted = true or cc.contentType = :nonUploadContentType)
                      and exists (
                            select bs.id
                            from BatchStudent bs
                            where bs.batch.id = cc.batch.id
                              and bs.batch.institute.id = :instituteId
                              and bs.student.id = :studentId
                      )
                      and (:batchId is null or cc.batch.id = :batchId)
                      and (:courseId is null or cc.course.id = :courseId)
                      and (:titleSearch is null or lower(cc.title) like lower(concat('%', :titleSearch, '%')))
                    """,
            countQuery = """
                    select count(cc.id)
                    from CourseContent cc
                    where cc.institute.id = :instituteId
                      and cc.deleted = false
                      and cc.status = :publishedStatus
                      and (cc.uploadCompleted = true or cc.contentType = :nonUploadContentType)
                      and exists (
                            select bs.id
                            from BatchStudent bs
                            where bs.batch.id = cc.batch.id
                              and bs.batch.institute.id = :instituteId
                              and bs.student.id = :studentId
                      )
                      and (:batchId is null or cc.batch.id = :batchId)
                      and (:courseId is null or cc.course.id = :courseId)
                      and (:titleSearch is null or lower(cc.title) like lower(concat('%', :titleSearch, '%')))
                    """)
    Page<CourseContent> findStudentVisibleContent(
            @Param("instituteId") Long instituteId,
            @Param("studentId") Long studentId,
            @Param("batchId") Long batchId,
            @Param("courseId") Long courseId,
            @Param("titleSearch") String titleSearch,
            @Param("publishedStatus") CourseContentStatus publishedStatus,
            @Param("nonUploadContentType") CourseContentType nonUploadContentType,
            Pageable pageable);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "uploadedByUser"})
    @Query("""
            select cc
            from CourseContent cc
            where cc.id = :contentId
              and cc.institute.id = :instituteId
              and cc.deleted = false
              and cc.status = :publishedStatus
              and (cc.uploadCompleted = true or cc.contentType = :nonUploadContentType)
              and exists (
                    select bs.id
                    from BatchStudent bs
                    where bs.batch.id = cc.batch.id
                      and bs.batch.institute.id = :instituteId
                      and bs.student.id = :studentId
              )
            """)
    Optional<CourseContent> findStudentVisibleContentById(
            @Param("contentId") Long contentId,
            @Param("instituteId") Long instituteId,
            @Param("studentId") Long studentId,
            @Param("publishedStatus") CourseContentStatus publishedStatus,
            @Param("nonUploadContentType") CourseContentType nonUploadContentType);
}
