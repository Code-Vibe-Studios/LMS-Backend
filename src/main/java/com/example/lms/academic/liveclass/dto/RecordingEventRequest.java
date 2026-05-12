package com.example.lms.academic.liveclass.dto;

import com.example.lms.academic.liveclass.enums.LiveClassRecordingEventType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RecordingEventRequest(
        @NotNull(message = "Recording event type is required")
        LiveClassRecordingEventType eventType,

        @NotBlank(message = "Room name is required")
        @Size(max = 255, message = "Room name must be at most 255 characters")
        String roomName,

        @Size(max = 255, message = "Session id must be at most 255 characters")
        String sessionId
) {
}
