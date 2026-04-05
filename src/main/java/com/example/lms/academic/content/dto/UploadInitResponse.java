package com.example.lms.academic.content.dto;

import java.util.Map;

public record UploadInitResponse(
        Long contentId,
        String objectKey,
        String presignedUploadUrl,
        Map<String, String> requiredHeaders,
        long uploadExpirySeconds
) {
}
