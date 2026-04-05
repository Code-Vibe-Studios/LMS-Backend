package com.example.lms.storage.dto;

import java.time.Instant;

public record PresignedDownloadUrlResponse(
        String url,
        long expirySeconds,
        Instant expiresAt
) {
}
