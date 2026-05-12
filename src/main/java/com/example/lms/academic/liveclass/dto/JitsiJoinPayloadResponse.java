package com.example.lms.academic.liveclass.dto;

import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import java.util.Map;

public record JitsiJoinPayloadResponse(
        Long sessionId,
        String domain,
        String roomName,
        String jwt,
        String displayName,
        String email,
        String role,
        String subject,
        boolean canStart,
        boolean canJoin,
        boolean recordingEnabled,
        boolean autoRecordingEnabled,
        LiveClassRecordingStatus recordingStatus,
        boolean serverSideRecordingTriggerSupported,
        String returnUrl,
        Map<String, Object> configOverrides
) {
}
