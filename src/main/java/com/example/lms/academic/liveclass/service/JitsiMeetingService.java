package com.example.lms.academic.liveclass.service;

import com.example.lms.academic.liveclass.dto.JitsiJoinPayloadResponse;
import com.example.lms.academic.liveclass.entity.LiveClassSession;
import com.example.lms.user.entity.User;
import java.util.Optional;

public interface JitsiMeetingService {

    String generateRoomName(Long instituteId, Long batchId);

    JitsiJoinPayloadResponse buildTeacherPayload(LiveClassSession session, User teacher);

    JitsiJoinPayloadResponse buildStudentPayload(LiveClassSession session, User student);

    Optional<String> generateJwt(LiveClassSession session, User user, boolean moderator);

    boolean isManagedRecordingSupported();
}
