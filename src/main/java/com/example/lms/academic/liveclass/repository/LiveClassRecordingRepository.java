package com.example.lms.academic.liveclass.repository;

import com.example.lms.academic.liveclass.entity.LiveClassRecording;
import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LiveClassRecordingRepository extends JpaRepository<LiveClassRecording, Long> {

    @Query("""
            select r
            from LiveClassRecording r
            join fetch r.session s
            join fetch s.course c
            join fetch s.batch b
            join fetch s.hostTeacher ht
            join fetch s.createdByAdmin ca
            where s.id = :sessionId and s.institute.id = :instituteId
            """)
    Optional<LiveClassRecording> findBySessionIdAndInstituteId(
            @Param("sessionId") Long sessionId,
            @Param("instituteId") Long instituteId);

    @Query("""
            select r
            from LiveClassRecording r
            join fetch r.session s
            join fetch s.course c
            join fetch s.batch b
            where r.id = :recordingId
              and (r.instituteId = :instituteId or (r.instituteId is null and s.institute.id = :instituteId))
            """)
    Optional<LiveClassRecording> findByIdAndInstituteId(
            @Param("recordingId") Long recordingId,
            @Param("instituteId") Long instituteId);

    @Query("""
            select r
            from LiveClassRecording r
            join fetch r.session s
            join fetch s.institute i
            join fetch s.course c
            join fetch s.batch b
            join fetch s.hostTeacher ht
            join fetch s.createdByAdmin ca
            where r.externalSessionId = :externalSessionId
            """)
    Optional<LiveClassRecording> findByExternalSessionId(
            @Param("externalSessionId") String externalSessionId);

    @Query("""
            select r
            from LiveClassRecording r
            join fetch r.session s
            join fetch s.institute i
            join fetch s.course c
            join fetch s.batch b
            join fetch s.hostTeacher ht
            join fetch s.createdByAdmin ca
            where r.objectKey = :objectKey
            """)
    Optional<LiveClassRecording> findByObjectKey(
            @Param("objectKey") String objectKey);

    @Query("""
            select r
            from LiveClassRecording r
            join fetch r.session s
            join fetch s.institute i
            join fetch s.course c
            join fetch s.batch b
            join fetch s.hostTeacher ht
            join fetch s.createdByAdmin ca
            where s.id = :liveClassId
            """)
    Optional<LiveClassRecording> findByLiveClassId(
            @Param("liveClassId") Long liveClassId);

    @Query("""
            select distinct r
            from LiveClassRecording r
            join fetch r.session s
            join fetch s.course c
            join fetch s.batch b
            where (r.instituteId = :instituteId or (r.instituteId is null and s.institute.id = :instituteId))
              and (r.batchId in :assignedBatchIds or (r.batchId is null and b.id in :assignedBatchIds))
              and r.visibleToStudents = true
              and r.processingStatus = :status
              and (:batchId is null or r.batchId = :batchId or (r.batchId is null and b.id = :batchId))
              and (:courseId is null or r.courseId = :courseId or (r.courseId is null and c.id = :courseId))
            order by r.availableAt desc, r.createdAt desc, r.id desc
            """)
    List<LiveClassRecording> findVisibleToStudent(
            @Param("instituteId") Long instituteId,
            @Param("assignedBatchIds") List<Long> assignedBatchIds,
            @Param("status") LiveClassRecordingStatus status,
            @Param("batchId") Long batchId,
            @Param("courseId") Long courseId);

    @Query("""
            select distinct r
            from LiveClassRecording r
            join fetch r.session s
            join fetch s.course c
            join fetch s.batch b
            where r.id = :recordingId
              and (r.instituteId = :instituteId or (r.instituteId is null and s.institute.id = :instituteId))
              and (r.batchId in :assignedBatchIds or (r.batchId is null and b.id in :assignedBatchIds))
              and r.visibleToStudents = true
              and r.processingStatus = :status
            """)
    Optional<LiveClassRecording> findVisibleToStudentById(
            @Param("recordingId") Long recordingId,
            @Param("instituteId") Long instituteId,
            @Param("assignedBatchIds") List<Long> assignedBatchIds,
            @Param("status") LiveClassRecordingStatus status);
}
