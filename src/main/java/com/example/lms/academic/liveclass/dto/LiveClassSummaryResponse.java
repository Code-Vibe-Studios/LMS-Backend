package com.example.lms.academic.liveclass.dto;

import com.example.lms.academic.liveclass.enums.LiveClassProvider;
import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import com.example.lms.academic.liveclass.enums.LiveClassStatus;
import java.time.Instant;

public record LiveClassSummaryResponse(
        Long id,
        Long courseId,
        String courseTitle,
        Long batchId,
        String batchName,
        Long hostTeacherId,
        String hostTeacherName,
        String title,
        String description,
        LiveClassProvider provider,
        LiveClassStatus status,
        LiveClassRecordingStatus recordingStatus,
        Instant recordingProcessingStartedAt,
        Instant recordingEstimatedAvailableAt,
        Long recordingAvailabilityEtaSeconds,
        Integer recordingProgressPercent,
        String recordingStatusMessage,
        String recordingFailureReason,
        Instant scheduledStartAt,
        Instant scheduledEndAt,
        Instant actualStartAt,
        Instant actualEndAt,
        boolean autoRecordEnabled,
        boolean attendanceRequired
) {
}
