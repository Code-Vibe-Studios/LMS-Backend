package com.example.lms.storage.service;

import com.example.lms.storage.dto.PresignedDownloadUrlResponse;
import com.example.lms.storage.dto.PresignedUploadUrlResponse;
import com.example.lms.storage.dto.StorageObjectMetadata;
import java.io.InputStream;

public interface StorageService {

    PresignedUploadUrlResponse generatePresignedUploadUrl(String objectKey, String mimeType);

    PresignedDownloadUrlResponse generatePresignedDownloadUrl(String objectKey, String responseFileName);

    PresignedDownloadUrlResponse generatePresignedGetUrl(String objectKey, String responseFileName, long expirySeconds);

    StorageObjectMetadata headObject(String objectKey);

    void uploadInputStream(String objectKey, InputStream inputStream, long contentLength, String mimeType);

    void deleteObject(String objectKey);

    String buildObjectKey(Long instituteId, Long courseId, Long batchId, Long contentId, String originalFileName);

    String buildSessionRecordingObjectKey(
            Long instituteId,
            Long courseId,
            Long batchId,
            Long sessionId,
            String originalFileName);

    String getBucketName();

    String buildPublicUrl(String objectKey);
}
