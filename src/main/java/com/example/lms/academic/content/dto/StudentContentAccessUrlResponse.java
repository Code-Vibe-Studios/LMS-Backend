package com.example.lms.academic.content.dto;

import java.time.Instant;

public record StudentContentAccessUrlResponse(
        Long contentId,
        String accessUrl,
        long expirySeconds,
        Instant expiresAt
) {
}
