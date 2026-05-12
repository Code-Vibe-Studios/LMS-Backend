package com.example.lms.academic.liveclass.dto;

import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import java.time.Instant;

public record RecordingStatusUpdateResponse(
        Long sessionId,
        String roomName,
        LiveClassRecordingStatus status,
        Instant processingStartedAt,
        Instant estimatedAvailableAt,
        Long availabilityEtaSeconds,
        Integer recordingProgressPercent,
        String statusMessage,
        String failureReason
) {
}
