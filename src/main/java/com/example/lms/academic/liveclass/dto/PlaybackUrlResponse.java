package com.example.lms.academic.liveclass.dto;

import java.time.Instant;

public record PlaybackUrlResponse(
        String url,
        Instant expiresAt,
        boolean canDownload
) {
}
