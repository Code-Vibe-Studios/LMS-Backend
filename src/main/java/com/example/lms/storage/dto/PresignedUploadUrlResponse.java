package com.example.lms.storage.dto;

import java.time.Instant;
import java.util.Map;

public record PresignedUploadUrlResponse(
        String url,
        Map<String, String> requiredHeaders,
        long expirySeconds,
        Instant expiresAt
) {
}
