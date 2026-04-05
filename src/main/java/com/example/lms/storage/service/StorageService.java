package com.example.lms.storage.service;

import com.example.lms.storage.dto.PresignedDownloadUrlResponse;
import com.example.lms.storage.dto.PresignedUploadUrlResponse;
import com.example.lms.storage.dto.StorageObjectMetadata;

public interface StorageService {

    PresignedUploadUrlResponse generatePresignedUploadUrl(String objectKey, String mimeType);

    PresignedDownloadUrlResponse generatePresignedDownloadUrl(String objectKey, String responseFileName);

    StorageObjectMetadata headObject(String objectKey);

    void deleteObject(String objectKey);

    String buildObjectKey(Long instituteId, Long courseId, Long batchId, Long contentId, String originalFileName);

    String getBucketName();

    String buildPublicUrl(String objectKey);
}
