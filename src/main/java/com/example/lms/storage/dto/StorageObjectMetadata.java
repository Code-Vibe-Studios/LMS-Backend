package com.example.lms.storage.dto;

import java.time.Instant;

public record StorageObjectMetadata(
        String eTag,
        Long contentLength,
        String contentType,
        Instant lastModified
) {
}
