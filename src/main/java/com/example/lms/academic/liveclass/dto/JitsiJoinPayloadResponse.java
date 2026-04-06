package com.example.lms.academic.liveclass.dto;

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
        Map<String, Object> configOverrides
) {
}
