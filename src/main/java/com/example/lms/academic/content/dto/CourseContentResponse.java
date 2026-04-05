package com.example.lms.academic.content.dto;

import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import com.example.lms.storage.enums.StorageProviderType;
import java.time.Instant;

public record CourseContentResponse(
        Long id,
        Long courseId,
        String courseTitle,
        Long batchId,
        String batchName,
        String title,
        String description,
        CourseContentType contentType,
        String fileName,
        String originalFileName,
        String contentTypeMime,
        Long fileSize,
        StorageProviderType storageProvider,
        Long durationSeconds,
        String thumbnailUrl,
        String externalUrl,
        Integer orderIndex,
        CourseContentStatus status,
        boolean uploadCompleted,
        Long uploadedByUserId,
        String uploadedByName,
        Integer progressPercent,
        Boolean completed,
        Instant lastAccessedAt,
        Instant createdAt,
        Instant updatedAt
) {
}
