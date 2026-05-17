package com.example.lms.storage.dto;

import com.example.lms.storage.enums.StorageResourceType;
import jakarta.validation.constraints.NotNull;

public record StorageDownloadUrlRequest(
        @NotNull(message = "Resource type is required")
        StorageResourceType resourceType,

        @NotNull(message = "Resource id is required")
        Long resourceId
) {
}
