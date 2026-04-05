package com.example.lms.academic.content.dto;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CompleteUploadRequest(
        @PositiveOrZero(message = "Duration seconds must be zero or greater")
        Long durationSeconds,

        @Size(max = 1000, message = "Thumbnail URL must be at most 1000 characters")
        String thumbnailUrl
) {
}
