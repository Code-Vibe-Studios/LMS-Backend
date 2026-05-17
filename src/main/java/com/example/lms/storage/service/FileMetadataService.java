package com.example.lms.storage.service;

import com.example.lms.common.exception.ValidationException;
import com.example.lms.storage.entity.FileMetadata;
import com.example.lms.storage.repository.FileMetadataRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Slf4j
@RequiredArgsConstructor
public class FileMetadataService {

    private final FileMetadataRepository fileMetadataRepository;

    @Transactional
    public FileMetadata upsert(
            Long instituteId,
            Long courseId,
            Long batchId,
            Long uploadedBy,
            String originalFileName,
            String storageKey,
            String mimeType,
            Long size,
            Instant uploadedAt) {
        String normalizedStorageKey = normalize(storageKey);
        if (instituteId == null || courseId == null || batchId == null || uploadedBy == null) {
            throw new ValidationException("File metadata context is incomplete");
        }
        if (!StringUtils.hasText(normalizedStorageKey)
                || !StringUtils.hasText(originalFileName)
                || !StringUtils.hasText(mimeType)
                || size == null
                || size <= 0) {
            throw new ValidationException("File metadata fields are invalid");
        }
        FileMetadata metadata = fileMetadataRepository.findByStorageKey(normalizedStorageKey)
                .orElseGet(FileMetadata::new);

        metadata.setInstituteId(instituteId);
        metadata.setCourseId(courseId);
        metadata.setBatchId(batchId);
        metadata.setUploadedBy(uploadedBy);
        metadata.setOriginalFileName(normalize(originalFileName));
        metadata.setStorageKey(normalizedStorageKey);
        metadata.setMimeType(normalize(mimeType));
        metadata.setSize(size);
        metadata.setUploadedAt(uploadedAt != null ? uploadedAt : Instant.now());

        FileMetadata saved = fileMetadataRepository.save(metadata);
        log.info(
                "Upserted file metadata id={} instituteId={} courseId={} batchId={} uploadedBy={} storageKey={} size={}",
                saved.getId(),
                saved.getInstituteId(),
                saved.getCourseId(),
                saved.getBatchId(),
                saved.getUploadedBy(),
                saved.getStorageKey(),
                saved.getSize());
        return saved;
    }

    private String normalize(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
