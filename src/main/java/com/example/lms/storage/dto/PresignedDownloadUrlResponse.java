package com.example.lms.storage.dto;

import java.util.Map;
import java.time.Instant;

public record PresignedDownloadUrlResponse(
        String url,
        String method,
        Map<String, String> requiredHeaders,
        long expirySeconds,
        Instant expiresAt
) {
}
