package com.example.lms.academic.liveclass.service;

import com.example.lms.academic.liveclass.dto.AttendanceExportFile;
import com.example.lms.academic.liveclass.dto.ParticipantEventRequest;
import com.example.lms.security.service.AuthenticatedUser;
import java.time.Instant;

public interface LiveClassAttendanceService {

    void recordJoin(AuthenticatedUser currentUser, Long sessionId);

    void recordLeave(AuthenticatedUser currentUser, Long sessionId);

    void recordParticipantEvent(AuthenticatedUser currentUser, Long sessionId, ParticipantEventRequest request);

    void reconcileOpenAttendances(Long sessionId, Instant sessionEndedAt);

    AttendanceExportFile exportAttendanceExcel(AuthenticatedUser currentUser, Long sessionId);
}
