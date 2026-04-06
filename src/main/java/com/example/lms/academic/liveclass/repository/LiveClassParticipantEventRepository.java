package com.example.lms.academic.liveclass.repository;

import com.example.lms.academic.liveclass.entity.LiveClassParticipantEvent;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveClassParticipantEventRepository extends JpaRepository<LiveClassParticipantEvent, Long> {

    Optional<LiveClassParticipantEvent> findTopBySession_IdAndUser_IdOrderByEventAtDesc(Long sessionId, Long userId);

    List<LiveClassParticipantEvent> findAllBySession_IdAndUser_IdOrderByEventAtAsc(Long sessionId, Long userId);

    List<LiveClassParticipantEvent> findAllBySession_IdOrderByUser_IdAscEventAtAsc(Long sessionId);
}
