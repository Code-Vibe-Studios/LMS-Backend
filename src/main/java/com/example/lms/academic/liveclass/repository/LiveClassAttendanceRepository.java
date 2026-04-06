package com.example.lms.academic.liveclass.repository;

import com.example.lms.academic.liveclass.entity.LiveClassAttendance;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LiveClassAttendanceRepository extends JpaRepository<LiveClassAttendance, Long> {

    Optional<LiveClassAttendance> findBySession_IdAndStudent_Id(Long sessionId, Long studentId);

    List<LiveClassAttendance> findAllBySession_Id(Long sessionId);

    @Query("""
            select a
            from LiveClassAttendance a
            join fetch a.student s
            join fetch a.session session
            join fetch session.course c
            join fetch session.batch b
            where session.id = :sessionId
            order by s.firstName asc, s.lastName asc, s.id asc
            """)
    List<LiveClassAttendance> findAllForExport(@Param("sessionId") Long sessionId);
}
