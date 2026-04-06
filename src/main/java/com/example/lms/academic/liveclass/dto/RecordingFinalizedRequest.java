package com.example.lms.academic.liveclass.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record RecordingFinalizedRequest(
        @NotNull(message = "Session id is required")
        Long sessionId,

        @NotBlank(message = "Room name is required")
        @Size(max = 255, message = "Room name must be at most 255 characters")
        String roomName,

        @NotBlank(message = "Object key is required")
        @Size(max = 1000, message = "Object key must be at most 1000 characters")
        String objectKey,

        @NotBlank(message = "File name is required")
        @Size(max = 255, message = "File name must be at most 255 characters")
        String fileName,

        @NotBlank(message = "Mime type is required")
        @Size(max = 255, message = "Mime type must be at most 255 characters")
        String mimeType,

        @NotNull(message = "Size is required")
        @Positive(message = "Size must be greater than zero")
        Long sizeBytes,

        @PositiveOrZero(message = "Duration must be zero or greater")
        Long durationSeconds,

        @Size(max = 255, message = "Checksum must be at most 255 characters")
        String checksum,

        Instant recordingStartedAt,
        Instant recordingEndedAt,
        Boolean visibleToStudents
) {
}
