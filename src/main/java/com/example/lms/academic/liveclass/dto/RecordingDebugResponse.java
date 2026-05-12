package com.example.lms.academic.liveclass.dto;

import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import java.time.Instant;

public record RecordingDebugResponse(
        String sessionId,
        Long recordingId,
        Long liveClassId,
        Long instituteId,
        Long courseId,
        Long batchId,
        Long teacherId,
        String roomName,
        LiveClassRecordingStatus status,
        boolean visibleToStudents,
        String objectKey,
        String metadataObjectKey,
        String recordingUrl,
        Instant availableAt,
        Instant createdAt,
        Instant updatedAt
) {
}
