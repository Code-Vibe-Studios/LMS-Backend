package com.example.lms.academic.liveclass.dto;

import com.example.lms.storage.enums.StorageProviderType;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record RecordingFinalizedRequest(
        @NotBlank(message = "Session id is required")
        @Size(max = 255, message = "Session id must be at most 255 characters")
        String sessionId,

        @NotBlank(message = "Room name is required")
        @Size(max = 255, message = "Room name must be at most 255 characters")
        String roomName,

        @Size(max = 1000, message = "Recording URL must be at most 1000 characters")
        String recordingUrl,

        @Size(max = 1000, message = "Object key must be at most 1000 characters")
        String objectKey,

        @Size(max = 1000, message = "Metadata object key must be at most 1000 characters")
        String metadataObjectKey,

        @NotNull(message = "Storage provider is required")
        StorageProviderType storageProvider,

        @JsonAlias("sizeBytes")
        @PositiveOrZero(message = "File size must be zero or greater")
        Long fileSizeBytes,

        @PositiveOrZero(message = "Duration must be zero or greater")
        Long durationSeconds,

        @JsonAlias("recordingStartedAt")
        Instant startedAt,

        @JsonAlias("recordingEndedAt")
        Instant endedAt
) {
}
