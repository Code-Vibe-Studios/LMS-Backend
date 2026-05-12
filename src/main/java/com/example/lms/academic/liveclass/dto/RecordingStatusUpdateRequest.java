package com.example.lms.academic.liveclass.dto;

import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record RecordingStatusUpdateRequest(
        @NotNull(message = "Session id is required")
        Long sessionId,

        @NotBlank(message = "Room name is required")
        @Size(max = 255, message = "Room name must be at most 255 characters")
        String roomName,

        @NotNull(message = "Recording status is required")
        LiveClassRecordingStatus status,

        Instant processingStartedAt,

        Instant estimatedAvailableAt,

        @Min(value = 0, message = "Recording progress percent must be between 0 and 100")
        @Max(value = 100, message = "Recording progress percent must be between 0 and 100")
        Integer recordingProgressPercent,

        @Size(max = 500, message = "Status message must be at most 500 characters")
        String statusMessage,

        @Size(max = 1000, message = "Failure reason must be at most 1000 characters")
        String failureReason
) {

    @AssertTrue(message = "Only RECORDING, PROCESSING, or FAILED recording status updates are supported")
    public boolean isSupportedStatus() {
        return status == LiveClassRecordingStatus.RECORDING
                || status == LiveClassRecordingStatus.PROCESSING
                || status == LiveClassRecordingStatus.FAILED;
    }

    @AssertTrue(message = "Failure reason is required when recording status is FAILED")
    public boolean isFailureReasonValid() {
        return status != LiveClassRecordingStatus.FAILED
                || (failureReason != null && !failureReason.trim().isEmpty());
    }
}
