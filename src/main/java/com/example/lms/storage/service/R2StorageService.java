package com.example.lms.storage.service;

import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.common.exception.StorageOperationException;
import com.example.lms.common.exception.ValidationException;
import com.example.lms.storage.config.StorageProperties;
import com.example.lms.storage.dto.PresignedDownloadUrlResponse;
import com.example.lms.storage.dto.PresignedUploadUrlResponse;
import com.example.lms.storage.dto.StorageObjectMetadata;
import java.io.InputStream;
import java.text.Normalizer;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

@Service
@Slf4j
@RequiredArgsConstructor
public class R2StorageService implements StorageService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final StorageProperties storageProperties;

    @Override
    public PresignedUploadUrlResponse generatePresignedUploadUrl(String objectKey, String mimeType) {
        try {
            validateObjectKey(objectKey);
            long expirySeconds = resolvePresignExpirySeconds(storageProperties.getR2().getPresignedUploadExpirySeconds());
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(getBucketName())
                    .key(objectKey)
                    .contentType(mimeType)
                    .build();

            PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofSeconds(expirySeconds))
                    .putObjectRequest(putObjectRequest)
                    .build();

            var presignedRequest = s3Presigner.presignPutObject(presignRequest);
            Map<String, String> requiredHeaders = resolveRequiredHeaders(presignedRequest.signedHeaders());

            return new PresignedUploadUrlResponse(
                    presignedRequest.url().toString(),
                    "PUT",
                    requiredHeaders,
                    expirySeconds,
                    Instant.now().plusSeconds(expirySeconds)
            );
        } catch (RuntimeException exception) {
            throw new StorageOperationException("Failed to generate upload URL", exception);
        }
    }

    @Override
    public PresignedDownloadUrlResponse generatePresignedDownloadUrl(String objectKey, String responseFileName) {
        return generatePresignedGetUrl(
                objectKey,
                responseFileName,
                storageProperties.getR2().getPresignedDownloadExpirySeconds());
    }

    @Override
    public PresignedDownloadUrlResponse generatePresignedGetUrl(String objectKey, String responseFileName, long expirySeconds) {
        try {
            validateObjectKey(objectKey);
            long resolvedExpirySeconds = resolvePresignExpirySeconds(expirySeconds);
            GetObjectRequest.Builder requestBuilder = GetObjectRequest.builder()
                    .bucket(getBucketName())
                    .key(objectKey);

            if (StringUtils.hasText(responseFileName)) {
                requestBuilder.responseContentDisposition("inline; filename=\"" + sanitizeFileName(responseFileName) + "\"");
            }

            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofSeconds(resolvedExpirySeconds))
                    .getObjectRequest(requestBuilder.build())
                    .build();

            var presignedRequest = s3Presigner.presignGetObject(presignRequest);
            return new PresignedDownloadUrlResponse(
                    presignedRequest.url().toString(),
                    "GET",
                    resolveRequiredHeaders(presignedRequest.signedHeaders()),
                    resolvedExpirySeconds,
                    Instant.now().plusSeconds(resolvedExpirySeconds)
            );
        } catch (RuntimeException exception) {
            throw new StorageOperationException("Failed to generate download URL", exception);
        }
    }

    @Override
    public StorageObjectMetadata headObject(String objectKey) {
        try {
            HeadObjectResponse response = s3Client.headObject(HeadObjectRequest.builder()
                    .bucket(getBucketName())
                    .key(objectKey)
                    .build());
            return new StorageObjectMetadata(
                    response.eTag(),
                    response.contentLength(),
                    response.contentType(),
                    response.lastModified()
            );
        } catch (S3Exception exception) {
            if (exception.statusCode() == 404) {
                throw new ResourceNotFoundException("Uploaded object was not found in storage");
            }
            throw new StorageOperationException("Failed to inspect object in storage", exception);
        } catch (RuntimeException exception) {
            throw new StorageOperationException("Failed to inspect object in storage", exception);
        }
    }

    @Override
    public void uploadInputStream(String objectKey, InputStream inputStream, long contentLength, String mimeType) {
        try {
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(getBucketName())
                            .key(objectKey)
                            .contentType(mimeType)
                            .build(),
                    RequestBody.fromInputStream(inputStream, contentLength)
            );
        } catch (RuntimeException exception) {
            throw new StorageOperationException("Failed to upload object to storage", exception);
        }
    }

    @Override
    public void deleteObject(String objectKey) {
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(getBucketName())
                    .key(objectKey)
                    .build());
        } catch (RuntimeException exception) {
            throw new StorageOperationException("Failed to delete object from storage", exception);
        }
    }

    @Override
    public String buildObjectKey(Long instituteId, Long courseId, Long batchId, Long contentId, String originalFileName) {
        String sanitizedFileName = sanitizeFileName(originalFileName);
        return "institutes/%d/courses/%d/batches/%d/content/%d/%s-%s".formatted(
                instituteId,
                courseId,
                batchId,
                contentId,
                UUID.randomUUID(),
                sanitizedFileName
        );
    }

    @Override
    public String buildSessionRecordingObjectKey(
            Long instituteId,
            Long courseId,
            Long batchId,
            Long sessionId,
            String originalFileName) {
        return "institutes/%d/courses/%d/batches/%d/sessions/%d/recordings/%s".formatted(
                instituteId,
                courseId,
                batchId,
                sessionId,
                sanitizeFileName(originalFileName)
        );
    }

    @Override
    public String getBucketName() {
        return storageProperties.getR2().getBucket();
    }

    @Override
    public String buildPublicUrl(String objectKey) {
        String publicDevUrl = storageProperties.getR2().getPublicDevUrl();
        if (!StringUtils.hasText(publicDevUrl)) {
            return null;
        }

        String normalizedBaseUrl = publicDevUrl.endsWith("/") ? publicDevUrl.substring(0, publicDevUrl.length() - 1) : publicDevUrl;
        return normalizedBaseUrl + "/" + objectKey;
    }

    private Map<String, String> resolveRequiredHeaders(Map<String, List<String>> signedHeaders) {
        if (signedHeaders == null || signedHeaders.isEmpty()) {
            return Map.of();
        }
        Map<String, String> resolvedHeaders = new LinkedHashMap<>();
        signedHeaders.forEach((headerName, values) -> {
            if (!StringUtils.hasText(headerName) || values == null || values.isEmpty()) {
                return;
            }
            if ("host".equalsIgnoreCase(headerName)) {
                return;
            }
            resolvedHeaders.put(headerName, String.join(",", values));
        });
        if (resolvedHeaders.isEmpty()) {
            log.debug("No client-supplied signed headers are required for this presigned request");
            return Map.of();
        }
        return Map.copyOf(resolvedHeaders);
    }

    private long resolvePresignExpirySeconds(long requestedExpirySeconds) {
        if (requestedExpirySeconds <= 0) {
            throw new ValidationException("Presigned URL expiry must be greater than zero");
        }
        long configuredMax = storageProperties.getR2().getMaxPresignedExpirySeconds();
        return Math.min(requestedExpirySeconds, configuredMax);
    }

    private void validateObjectKey(String objectKey) {
        if (!StringUtils.hasText(objectKey)) {
            throw new ValidationException("Storage object key is required");
        }
        String trimmedObjectKey = objectKey.trim();
        if (trimmedObjectKey.startsWith("/")
                || trimmedObjectKey.contains("..")
                || trimmedObjectKey.contains("\\")
                || trimmedObjectKey.contains("//")) {
            throw new ValidationException("Invalid storage object key");
        }
    }

    private String sanitizeFileName(String originalFileName) {
        String rawFileName = originalFileName;
        int separatorIndex = Math.max(rawFileName.lastIndexOf('/'), rawFileName.lastIndexOf('\\'));
        if (separatorIndex >= 0) {
            rawFileName = rawFileName.substring(separatorIndex + 1);
        }

        String normalized = Normalizer.normalize(rawFileName, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String sanitized = normalized
                .replaceAll("[^A-Za-z0-9._-]", "-")
                .replaceAll("-{2,}", "-")
                .replaceAll("^[.-]+", "")
                .replaceAll("[.-]+$", "");

        return StringUtils.hasText(sanitized) ? sanitized : "file";
    }
}
