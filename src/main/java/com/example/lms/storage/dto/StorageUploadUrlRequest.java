package com.example.lms.storage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StorageUploadUrlRequest(
        @NotNull(message = "Content id is required")
        Long contentId,

        @NotBlank(message = "Mime type is required")
        String mimeType,

        @NotNull(message = "File size is required")
        @Positive(message = "File size must be greater than zero")
        Long fileSize
) {
}
