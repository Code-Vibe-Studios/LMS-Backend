package com.example.lms.storage.dto;

import com.example.lms.storage.enums.StorageResourceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StorageUploadCompleteRequest(
        @NotNull(message = "Resource type is required")
        StorageResourceType resourceType,

        @NotNull(message = "Resource id is required")
        Long resourceId,

        @NotBlank(message = "Storage key is required")
        String storageKey,

        @NotBlank(message = "Original file name is required")
        String originalFileName,

        @NotBlank(message = "Mime type is required")
        String mimeType,

        @NotNull(message = "File size is required")
        @Positive(message = "File size must be greater than zero")
        Long size
) {
}
