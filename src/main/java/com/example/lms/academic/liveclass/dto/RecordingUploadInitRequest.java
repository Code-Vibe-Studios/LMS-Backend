package com.example.lms.academic.liveclass.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RecordingUploadInitRequest(
        @NotNull(message = "Session id is required")
        Long sessionId,

        @NotBlank(message = "Room name is required")
        @Size(max = 255, message = "Room name must be at most 255 characters")
        String roomName,

        @NotBlank(message = "File name is required")
        @Size(max = 255, message = "File name must be at most 255 characters")
        String fileName,

        @NotBlank(message = "Mime type is required")
        @Size(max = 255, message = "Mime type must be at most 255 characters")
        String mimeType,

        Boolean visibleToStudents
) {
}
