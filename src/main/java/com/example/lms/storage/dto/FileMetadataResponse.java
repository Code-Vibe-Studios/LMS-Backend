package com.example.lms.storage.dto;

import java.time.Instant;

public record FileMetadataResponse(
        Long id,
        Long instituteId,
        Long courseId,
        Long batchId,
        Long uploadedBy,
        String originalFileName,
        String storageKey,
        String mimeType,
        Long size,
        Instant uploadedAt
) {
}
