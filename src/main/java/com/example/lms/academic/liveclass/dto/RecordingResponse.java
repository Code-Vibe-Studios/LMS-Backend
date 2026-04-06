package com.example.lms.academic.liveclass.dto;

import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import java.time.Instant;

public record RecordingResponse(
        Long id,
        Long sessionId,
        String sessionTitle,
        Long courseId,
        String courseTitle,
        Long batchId,
        String batchName,
        String originalFileName,
        String mimeType,
        Long sizeBytes,
        Long durationSeconds,
        String checksum,
        Instant recordingStartedAt,
        Instant recordingEndedAt,
        LiveClassRecordingStatus processingStatus,
        boolean visibleToStudents,
        Instant createdAt
) {
}
