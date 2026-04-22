package com.example.lms.academic.liveclass.dto;

import com.example.lms.storage.dto.PresignedUploadUrlResponse;

public record RecordingUploadInitResponse(
        Long sessionId,
        String roomName,
        String bucketName,
        String objectKey,
        String mimeType,
        boolean visibleToStudents,
        PresignedUploadUrlResponse upload,
        String statusCallbackPath,
        String finalizeCallbackPath,
        String sharedSecretHeaderName
) {
}
