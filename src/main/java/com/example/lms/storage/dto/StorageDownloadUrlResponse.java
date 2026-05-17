package com.example.lms.storage.dto;

import com.example.lms.storage.enums.StorageResourceType;
import java.time.Instant;
import java.util.Map;

public record StorageDownloadUrlResponse(
        StorageResourceType resourceType,
        Long resourceId,
        String objectKey,
        String downloadUrl,
        String method,
        Map<String, String> requiredHeaders,
        long expirySeconds,
        Instant expiresAt
) {
}
