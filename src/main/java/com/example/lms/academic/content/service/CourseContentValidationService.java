package com.example.lms.academic.content.service;

import com.example.lms.academic.content.dto.ReorderCourseContentRequest;
import com.example.lms.academic.content.dto.UpdateCourseContentRequest;
import com.example.lms.academic.content.dto.UploadInitRequest;
import com.example.lms.academic.content.entity.CourseContent;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import com.example.lms.common.exception.BusinessRuleException;
import com.example.lms.common.exception.FileSizeLimitExceededException;
import com.example.lms.common.exception.InvalidFileTypeException;
import com.example.lms.common.exception.ValidationException;
import com.example.lms.storage.config.StorageProperties;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class CourseContentValidationService {

    private static final String OPEN_XML_DOCUMENT_PREFIX = "application/vnd.openxmlformats-officedocument.";
    private static final String VIDEO_MIME_PREFIX = "video/";
    private static final String IMAGE_MIME_PREFIX = "image/";

    private final StorageProperties storageProperties;

    public CourseContentType validateUploadInitRequest(UploadInitRequest request) {
        String mimeType = normalizeMimeType(request.mimeType());
        CourseContentType resolvedContentType = resolveContentType(mimeType);

        if (resolvedContentType == CourseContentType.OTHER || !isAllowedMimeType(mimeType)) {
            throw new InvalidFileTypeException("Unsupported file type: " + mimeType);
        }

        validateFileSize(request.fileSize(), resolveMaxAllowedSize(resolvedContentType), resolvedContentType.name().toLowerCase(Locale.ROOT));
        return resolvedContentType;
    }

    public void validateUpdateRequest(CourseContent content, UpdateCourseContentRequest request) {
        if (content.getContentType() == CourseContentType.OTHER && !StringUtils.hasText(request.externalUrl())) {
            throw new ValidationException("External URL is required for OTHER content");
        }
        if (content.getContentType() != CourseContentType.OTHER && StringUtils.hasText(request.externalUrl())) {
            throw new ValidationException("External URL can only be set for OTHER content");
        }
    }

    public void validateReadyForUploadCompletion(CourseContent content) {
        if (content.isDeleted()) {
            throw new ValidationException("Deleted content cannot be completed");
        }
        if (content.isUploadCompleted()) {
            throw new BusinessRuleException("Upload has already been completed");
        }
        if (content.getInstitute() == null
                || content.getCourse() == null
                || content.getBatch() == null
                || content.getUploadedByUser() == null) {
            throw new BusinessRuleException("Content metadata is incomplete and cannot be finalized");
        }
        if (!StringUtils.hasText(content.getObjectKey())) {
            throw new BusinessRuleException("Content does not have a storage object key");
        }
        if (!StringUtils.hasText(content.getOriginalFileName())) {
            throw new BusinessRuleException("Content does not have an original file name");
        }
    }

    public void validateUploadConfirmationMetadata(CourseContent content, Long actualSize, String actualMimeType) {
        String normalizedActualMimeType = normalizeMimeType(actualMimeType);
        CourseContentType actualContentType = resolveContentType(normalizedActualMimeType);
        if (actualContentType == CourseContentType.OTHER || !isAllowedMimeType(normalizedActualMimeType)) {
            throw new InvalidFileTypeException("Unsupported file type: " + normalizedActualMimeType);
        }
        if (actualSize != null && content.getFileSize() != null && !actualSize.equals(content.getFileSize())) {
            throw new BusinessRuleException("Uploaded file size does not match initialized metadata");
        }

        String expectedMimeType = normalizeMimeType(content.getContentTypeMime());
        if (StringUtils.hasText(expectedMimeType) && StringUtils.hasText(normalizedActualMimeType)
                && !expectedMimeType.equals(normalizedActualMimeType)) {
            throw new BusinessRuleException("Uploaded file type does not match initialized metadata");
        }

        if (content.getContentType() != null && content.getContentType() != actualContentType) {
            throw new BusinessRuleException("Uploaded file type category does not match initialized metadata");
        }
    }

    public void validateReorderRequest(ReorderCourseContentRequest request) {
        Set<Long> contentIds = new HashSet<>();
        Set<Integer> orderIndexes = new HashSet<>();
        request.items().forEach(item -> {
            if (!contentIds.add(item.contentId())) {
                throw new ValidationException("Duplicate content id found in reorder request: " + item.contentId());
            }
            if (!orderIndexes.add(item.orderIndex())) {
                throw new ValidationException("Duplicate order index found in reorder request: " + item.orderIndex());
            }
        });
    }

    public void validateStatusTransition(CourseContent content, CourseContentStatus targetStatus) {
        if (content.isDeleted()) {
            throw new ValidationException("Deleted content cannot be updated");
        }
        if (targetStatus == CourseContentStatus.PUBLISHED
                && content.getContentType() != CourseContentType.OTHER
                && !content.isUploadCompleted()) {
            throw new BusinessRuleException("Content must finish uploading before it can be published");
        }
    }

    public boolean isAllowedMimeType(String mimeType) {
        String normalizedMimeType = normalizeMimeType(mimeType);
        if (!StringUtils.hasText(normalizedMimeType)) {
            return false;
        }

        return normalizedMimeType.startsWith(VIDEO_MIME_PREFIX)
                || normalizedMimeType.startsWith(IMAGE_MIME_PREFIX)
                || storageProperties.getContent().getAllowedDocumentMimeTypes().contains(normalizedMimeType)
                || normalizedMimeType.startsWith(OPEN_XML_DOCUMENT_PREFIX);
    }

    public CourseContentType resolveContentType(String mimeType) {
        String normalizedMimeType = normalizeMimeType(mimeType);
        if (!StringUtils.hasText(normalizedMimeType)) {
            return CourseContentType.OTHER;
        }
        if (normalizedMimeType.startsWith(VIDEO_MIME_PREFIX)) {
            return CourseContentType.VIDEO;
        }
        if (normalizedMimeType.startsWith(IMAGE_MIME_PREFIX)) {
            return CourseContentType.IMAGE;
        }
        if (storageProperties.getContent().getAllowedDocumentMimeTypes().contains(normalizedMimeType)
                || normalizedMimeType.startsWith(OPEN_XML_DOCUMENT_PREFIX)) {
            return CourseContentType.DOCUMENT;
        }
        return CourseContentType.OTHER;
    }

    public String normalizeMimeType(String mimeType) {
        if (mimeType == null) {
            return null;
        }

        String normalizedMimeType = mimeType.trim().toLowerCase(Locale.ROOT);
        int parameterSeparatorIndex = normalizedMimeType.indexOf(';');
        if (parameterSeparatorIndex >= 0) {
            normalizedMimeType = normalizedMimeType.substring(0, parameterSeparatorIndex).trim();
        }
        return normalizedMimeType;
    }

    private long resolveMaxAllowedSize(CourseContentType contentType) {
        return switch (contentType) {
            case VIDEO -> storageProperties.getContent().getMaxVideoSize();
            case IMAGE -> storageProperties.getContent().getMaxImageSize();
            case DOCUMENT -> storageProperties.getContent().getMaxDocumentSize();
            case OTHER -> 0L;
        };
    }

    private void validateFileSize(Long actualSize, long maxAllowedSize, String label) {
        if (actualSize == null || actualSize <= 0) {
            throw new ValidationException("File size must be greater than zero");
        }
        if (actualSize > maxAllowedSize) {
            throw new FileSizeLimitExceededException("Maximum allowed " + label + " file size is " + maxAllowedSize + " bytes");
        }
    }

}
