package com.example.lms.academic.liveclass.repository;

import com.example.lms.academic.liveclass.entity.LiveClassSession;
import com.example.lms.academic.liveclass.enums.LiveClassStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LiveClassSessionRepository extends JpaRepository<LiveClassSession, Long> {

    boolean existsByRoomName(String roomName);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "hostTeacher", "createdByAdmin"})
    Optional<LiveClassSession> findByIdAndInstitute_Id(Long id, Long instituteId);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "hostTeacher", "createdByAdmin"})
    Optional<LiveClassSession> findByRoomName(String roomName);

    @EntityGraph(attributePaths = {"institute", "course", "batch", "hostTeacher", "createdByAdmin"})
    @Query("""
            select s
            from LiveClassSession s
            where s.id = :id
            """)
    Optional<LiveClassSession> findDetailedById(@Param("id") Long id);

    @Query("""
            select distinct s
            from LiveClassSession s
            join fetch s.course c
            join fetch s.batch b
            join fetch s.hostTeacher ht
            join fetch s.createdByAdmin ca
            where s.institute.id = :instituteId
              and (:batchId is null or b.id = :batchId)
              and (:courseId is null or c.id = :courseId)
              and (:status is null or s.status = :status)
            order by s.scheduledStartAt desc, s.id desc
            """)
    List<LiveClassSession> findInstituteSessions(
            @Param("instituteId") Long instituteId,
            @Param("batchId") Long batchId,
            @Param("courseId") Long courseId,
            @Param("status") LiveClassStatus status);

    @Query("""
            select distinct s
            from LiveClassSession s
            join fetch s.course c
            join fetch s.batch b
            join fetch s.hostTeacher ht
            join fetch s.createdByAdmin ca
            join BatchTeacher bt on bt.batch.id = b.id
            where s.institute.id = :instituteId
              and bt.teacher.id = :teacherId
              and (:batchId is null or b.id = :batchId)
              and (:courseId is null or c.id = :courseId)
              and (:status is null or s.status = :status)
            order by s.scheduledStartAt desc, s.id desc
            """)
    List<LiveClassSession> findTeacherSessions(
            @Param("instituteId") Long instituteId,
            @Param("teacherId") Long teacherId,
            @Param("batchId") Long batchId,
            @Param("courseId") Long courseId,
            @Param("status") LiveClassStatus status);

    @Query("""
            select distinct s
            from LiveClassSession s
            join fetch s.course c
            join fetch s.batch b
            join fetch s.hostTeacher ht
            join fetch s.createdByAdmin ca
            join BatchStudent bs on bs.batch.id = b.id
            where s.institute.id = :instituteId
              and bs.student.id = :studentId
              and (:batchId is null or b.id = :batchId)
              and (:courseId is null or c.id = :courseId)
              and (:status is null or s.status = :status)
            order by s.scheduledStartAt desc, s.id desc
            """)
    List<LiveClassSession> findStudentSessions(
            @Param("instituteId") Long instituteId,
            @Param("studentId") Long studentId,
            @Param("batchId") Long batchId,
            @Param("courseId") Long courseId,
            @Param("status") LiveClassStatus status);
}
