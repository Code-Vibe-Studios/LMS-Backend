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
            select distinct r
            from LiveClassRecording r
            join fetch r.session s
            join fetch s.course c
            join fetch s.batch b
            join BatchStudent bs on bs.batch.id = b.id
            where s.institute.id = :instituteId
              and bs.student.id = :studentId
              and r.visibleToStudents = true
              and r.processingStatus = :status
              and (:batchId is null or b.id = :batchId)
              and (:courseId is null or c.id = :courseId)
            order by r.createdAt desc, r.id desc
            """)
    List<LiveClassRecording> findVisibleToStudent(
            @Param("instituteId") Long instituteId,
            @Param("studentId") Long studentId,
            @Param("status") LiveClassRecordingStatus status,
            @Param("batchId") Long batchId,
            @Param("courseId") Long courseId);

    @Query("""
            select distinct r
            from LiveClassRecording r
            join fetch r.session s
            join fetch s.course c
            join fetch s.batch b
            join BatchStudent bs on bs.batch.id = b.id
            where r.id = :recordingId
              and s.institute.id = :instituteId
              and bs.student.id = :studentId
              and r.visibleToStudents = true
              and r.processingStatus = :status
            """)
    Optional<LiveClassRecording> findVisibleToStudentById(
            @Param("recordingId") Long recordingId,
            @Param("instituteId") Long instituteId,
            @Param("studentId") Long studentId,
            @Param("status") LiveClassRecordingStatus status);
}
