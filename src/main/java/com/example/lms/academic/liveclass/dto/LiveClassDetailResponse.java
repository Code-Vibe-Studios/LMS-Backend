package com.example.lms.academic.liveclass.dto;

import com.example.lms.academic.liveclass.enums.LiveClassProvider;
import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import com.example.lms.academic.liveclass.enums.LiveClassStatus;
import java.time.Instant;

public record LiveClassDetailResponse(
        Long id,
        Long instituteId,
        Long courseId,
        String courseTitle,
        Long batchId,
        String batchName,
        Long hostTeacherId,
        String hostTeacherName,
        Long createdByAdminId,
        String createdByAdminName,
        String title,
        String description,
        LiveClassProvider provider,
        String jitsiDomain,
        String roomName,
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
        boolean attendanceRequired,
        RecordingResponse recording,
        Instant createdAt,
        Instant updatedAt
) {
}
