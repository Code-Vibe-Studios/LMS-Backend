package com.example.lms.storage.dto;

import java.time.Instant;
import java.util.Map;

public record StorageUploadUrlResponse(
        Long contentId,
        String objectKey,
        String uploadUrl,
        String method,
        Map<String, String> requiredHeaders,
        long expirySeconds,
        Instant expiresAt
) {
}
