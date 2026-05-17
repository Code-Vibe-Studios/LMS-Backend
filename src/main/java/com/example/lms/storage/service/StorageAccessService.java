package com.example.lms.storage.service;

import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.batch.repository.BatchTeacherRepository;
import com.example.lms.academic.content.entity.CourseContent;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import com.example.lms.academic.content.repository.CourseContentRepository;
import com.example.lms.academic.content.service.CourseContentAuthorizationService;
import com.example.lms.academic.content.service.CourseContentValidationService;
import com.example.lms.academic.liveclass.entity.LiveClassRecording;
import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import com.example.lms.academic.liveclass.repository.LiveClassRecordingRepository;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.exception.ForbiddenOperationException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.common.exception.ValidationException;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.storage.dto.FileMetadataResponse;
import com.example.lms.storage.dto.StorageDownloadUrlRequest;
import com.example.lms.storage.dto.StorageDownloadUrlResponse;
import com.example.lms.storage.dto.StorageUploadCompleteRequest;
import com.example.lms.storage.dto.StorageUploadUrlRequest;
import com.example.lms.storage.dto.StorageUploadUrlResponse;
import com.example.lms.storage.enums.StorageResourceType;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Slf4j
@RequiredArgsConstructor
public class StorageAccessService {

    private final StorageService storageService;
    private final FileMetadataService fileMetadataService;
    private final CourseContentRepository courseContentRepository;
    private final CourseContentAuthorizationService courseContentAuthorizationService;
    private final CourseContentValidationService courseContentValidationService;
    private final LiveClassRecordingRepository liveClassRecordingRepository;
    private final BatchStudentRepository batchStudentRepository;
    private final BatchTeacherRepository batchTeacherRepository;
    private final StorageObjectKeyValidator storageObjectKeyValidator;

    @Transactional(readOnly = true)
    public StorageUploadUrlResponse generateCourseContentUploadUrl(
            AuthenticatedUser currentUser,
            StorageUploadUrlRequest request) {
        courseContentAuthorizationService.validateTeacherRole(currentUser);
        CourseContent content = courseContentAuthorizationService.validateTeacherCanManageContent(
                request.contentId(),
                currentUser.id(),
                currentUser.instituteId());
        courseContentAuthorizationService.validateUploadOwnership(currentUser, content);
        courseContentValidationService.validateReadyForUploadCompletion(content);

        String expectedMimeType = courseContentValidationService.normalizeMimeType(content.getContentTypeMime());
        String requestedMimeType = courseContentValidationService.normalizeMimeType(request.mimeType());
        if (!StringUtils.hasText(expectedMimeType) || !expectedMimeType.equals(requestedMimeType)) {
            throw new ValidationException("Mime type does not match initialized upload metadata");
        }
        if (content.getFileSize() != null && !content.getFileSize().equals(request.fileSize())) {
            throw new ValidationException("File size does not match initialized upload metadata");
        }
        storageObjectKeyValidator.validateCourseContentKey(
                content.getObjectKey(),
                content.getInstitute().getId(),
                content.getCourse().getId(),
                content.getBatch().getId(),
                content.getId());

        var presigned = storageService.generatePresignedUploadUrl(content.getObjectKey(), expectedMimeType);
        log.info(
                "Generated content upload URL contentId={} instituteId={} teacherId={} objectKey={} expirySeconds={}",
                content.getId(),
                currentUser.instituteId(),
                currentUser.id(),
                content.getObjectKey(),
                presigned.expirySeconds());
        return new StorageUploadUrlResponse(
                content.getId(),
                content.getObjectKey(),
                presigned.url(),
                presigned.method(),
                presigned.requiredHeaders(),
                presigned.expirySeconds(),
                presigned.expiresAt());
    }

    @Transactional(readOnly = true)
    public StorageDownloadUrlResponse generateDownloadUrl(
            AuthenticatedUser currentUser,
            StorageDownloadUrlRequest request) {
        return switch (request.resourceType()) {
            case COURSE_CONTENT -> buildCourseContentDownloadUrl(currentUser, request.resourceId());
            case LIVE_CLASS_RECORDING -> buildLiveClassRecordingDownloadUrl(currentUser, request.resourceId());
        };
    }

    @Transactional
    public FileMetadataResponse completeUpload(
            AuthenticatedUser currentUser,
            StorageUploadCompleteRequest request) {
        return switch (request.resourceType()) {
            case COURSE_CONTENT -> completeCourseContentUpload(currentUser, request);
            case LIVE_CLASS_RECORDING -> completeRecordingUpload(currentUser, request);
        };
    }

    private StorageDownloadUrlResponse buildCourseContentDownloadUrl(AuthenticatedUser currentUser, Long contentId) {
        CourseContent content = switch (currentUser.role()) {
            case STUDENT -> courseContentAuthorizationService.validateStudentCanViewContent(
                    contentId,
                    currentUser.id(),
                    currentUser.instituteId());
            case TEACHER -> courseContentAuthorizationService.validateTeacherCanViewContent(
                    contentId,
                    currentUser.id(),
                    currentUser.instituteId());
            case INSTITUTE_ADMIN, MANAGER -> courseContentRepository.findByIdAndDeletedFalse(contentId)
                    .filter(value -> value.getInstitute().getId().equals(currentUser.instituteId()))
                    .orElseThrow(() -> new ResourceNotFoundException("Content not found"));
            default -> throw new ForbiddenOperationException("Unsupported role for course content access");
        };

        validateStorageBackedContent(content);
        var presigned = storageService.generatePresignedDownloadUrl(content.getObjectKey(), content.getOriginalFileName());
        return new StorageDownloadUrlResponse(
                StorageResourceType.COURSE_CONTENT,
                content.getId(),
                content.getObjectKey(),
                presigned.url(),
                presigned.method(),
                presigned.requiredHeaders(),
                presigned.expirySeconds(),
                presigned.expiresAt());
    }

    private StorageDownloadUrlResponse buildLiveClassRecordingDownloadUrl(AuthenticatedUser currentUser, Long recordingId) {
        LiveClassRecording recording = switch (currentUser.role()) {
            case STUDENT -> {
                List<Long> assignedBatchIds = batchStudentRepository.findAssignedBatchIds(
                        currentUser.id(),
                        currentUser.instituteId());
                if (assignedBatchIds.isEmpty()) {
                    throw new ResourceNotFoundException("Recording not found");
                }
                yield liveClassRecordingRepository.findVisibleToStudentById(
                                recordingId,
                                currentUser.instituteId(),
                                assignedBatchIds,
                                LiveClassRecordingStatus.AVAILABLE)
                        .orElseThrow(() -> new ResourceNotFoundException("Recording not found"));
            }
            case TEACHER -> {
                LiveClassRecording result = liveClassRecordingRepository.findByIdAndInstituteId(
                                recordingId,
                                currentUser.instituteId())
                        .orElseThrow(() -> new ResourceNotFoundException("Recording not found"));
                Long recordingBatchId = resolveRecordingBatchId(result);
                if (!batchTeacherRepository.existsByBatch_IdAndBatch_Institute_IdAndTeacher_Id(
                        recordingBatchId,
                        currentUser.instituteId(),
                        currentUser.id())) {
                    throw new ForbiddenOperationException("Teacher is not assigned to this recording batch");
                }
                yield result;
            }
            case INSTITUTE_ADMIN, MANAGER -> liveClassRecordingRepository.findByIdAndInstituteId(
                            recordingId,
                            currentUser.instituteId())
                    .orElseThrow(() -> new ResourceNotFoundException("Recording not found"));
            default -> throw new ForbiddenOperationException("Unsupported role for recording access");
        };

        if (!StringUtils.hasText(recording.getObjectKey())) {
            throw new ValidationException("Recording file is not available");
        }
        var presigned = storageService.generatePresignedGetUrl(
                recording.getObjectKey(),
                recording.getOriginalFileName(),
                600);
        return new StorageDownloadUrlResponse(
                StorageResourceType.LIVE_CLASS_RECORDING,
                recording.getId(),
                recording.getObjectKey(),
                presigned.url(),
                presigned.method(),
                presigned.requiredHeaders(),
                presigned.expirySeconds(),
                presigned.expiresAt());
    }

    private FileMetadataResponse completeCourseContentUpload(
            AuthenticatedUser currentUser,
            StorageUploadCompleteRequest request) {
        courseContentAuthorizationService.validateTeacherRole(currentUser);
        CourseContent content = courseContentAuthorizationService.validateTeacherCanManageContent(
                request.resourceId(),
                currentUser.id(),
                currentUser.instituteId());
        courseContentAuthorizationService.validateUploadOwnership(currentUser, content);
        validateStorageBackedContent(content);

        String normalizedStorageKey = request.storageKey().trim();
        if (!normalizedStorageKey.equals(content.getObjectKey())) {
            throw new ValidationException("Storage key does not match content object key");
        }
        storageObjectKeyValidator.validateCourseContentKey(
                normalizedStorageKey,
                content.getInstitute().getId(),
                content.getCourse().getId(),
                content.getBatch().getId(),
                content.getId());

        var metadata = storageService.headObject(normalizedStorageKey);
        if (metadata.contentLength() != null && !metadata.contentLength().equals(request.size())) {
            throw new ValidationException("Uploaded file size does not match storage metadata");
        }
        String normalizedMimeType = courseContentValidationService.normalizeMimeType(request.mimeType());
        if (StringUtils.hasText(metadata.contentType())
                && !normalizedMimeType.equals(courseContentValidationService.normalizeMimeType(metadata.contentType()))) {
            throw new ValidationException("Uploaded mime type does not match storage metadata");
        }

        var savedMetadata = fileMetadataService.upsert(
                content.getInstitute().getId(),
                content.getCourse().getId(),
                content.getBatch().getId(),
                currentUser.id(),
                request.originalFileName(),
                normalizedStorageKey,
                normalizedMimeType,
                request.size(),
                Instant.now());
        return toFileMetadataResponse(savedMetadata);
    }

    private FileMetadataResponse completeRecordingUpload(
            AuthenticatedUser currentUser,
            StorageUploadCompleteRequest request) {
        LiveClassRecording recording = liveClassRecordingRepository.findByIdAndInstituteId(
                        request.resourceId(),
                        currentUser.instituteId())
                .orElseThrow(() -> new ResourceNotFoundException("Recording not found"));

        if (currentUser.role() == RoleType.TEACHER) {
            Long recordingBatchId = resolveRecordingBatchId(recording);
            if (!batchTeacherRepository.existsByBatch_IdAndBatch_Institute_IdAndTeacher_Id(
                    recordingBatchId,
                    currentUser.instituteId(),
                    currentUser.id())) {
                throw new ForbiddenOperationException("Teacher is not assigned to this recording batch");
            }
        } else if (currentUser.role() != RoleType.INSTITUTE_ADMIN && currentUser.role() != RoleType.MANAGER) {
            throw new ForbiddenOperationException("Only institute admins, managers, or assigned teachers can complete recording uploads");
        }

        String normalizedStorageKey = request.storageKey().trim();
        if (StringUtils.hasText(recording.getObjectKey()) && !normalizedStorageKey.equals(recording.getObjectKey())) {
            throw new ValidationException("Storage key does not match recording object key");
        }
        if (normalizedStorageKey.startsWith("institutes/")) {
            storageObjectKeyValidator.validateRecordingKey(
                    normalizedStorageKey,
                    recording.getInstituteId() != null ? recording.getInstituteId() : recording.getSession().getInstitute().getId(),
                    recording.getCourseId() != null ? recording.getCourseId() : recording.getSession().getCourse().getId(),
                    resolveRecordingBatchId(recording),
                    recording.getSession().getId());
        }

        var metadata = storageService.headObject(normalizedStorageKey);
        if (metadata.contentLength() != null && !metadata.contentLength().equals(request.size())) {
            throw new ValidationException("Uploaded file size does not match storage metadata");
        }
        String normalizedMimeType = courseContentValidationService.normalizeMimeType(request.mimeType());
        if (StringUtils.hasText(metadata.contentType())
                && !normalizedMimeType.equals(courseContentValidationService.normalizeMimeType(metadata.contentType()))) {
            throw new ValidationException("Uploaded mime type does not match storage metadata");
        }

        var savedMetadata = fileMetadataService.upsert(
                recording.getInstituteId() != null ? recording.getInstituteId() : recording.getSession().getInstitute().getId(),
                recording.getCourseId() != null ? recording.getCourseId() : recording.getSession().getCourse().getId(),
                resolveRecordingBatchId(recording),
                recording.getTeacherId() != null ? recording.getTeacherId() : recording.getSession().getHostTeacher().getId(),
                request.originalFileName(),
                normalizedStorageKey,
                normalizedMimeType,
                request.size(),
                Instant.now());
        return toFileMetadataResponse(savedMetadata);
    }

    private Long resolveRecordingBatchId(LiveClassRecording recording) {
        if (recording.getBatchId() != null) {
            return recording.getBatchId();
        }
        if (recording.getSession() != null && recording.getSession().getBatch() != null) {
            return recording.getSession().getBatch().getId();
        }
        throw new ValidationException("Recording batch mapping is missing");
    }

    private void validateStorageBackedContent(CourseContent content) {
        if (!StringUtils.hasText(content.getObjectKey())) {
            throw new ValidationException("Content is not backed by storage");
        }
        if (content.getContentType() == CourseContentType.OTHER) {
            throw new ValidationException("External content does not support signed storage URLs");
        }
        if (content.getStatus() != CourseContentStatus.PUBLISHED
                && content.getStatus() != CourseContentStatus.DRAFT
                && content.getStatus() != CourseContentStatus.ARCHIVED) {
            throw new ValidationException("Content status is not eligible for signed storage URLs");
        }
    }

    private FileMetadataResponse toFileMetadataResponse(com.example.lms.storage.entity.FileMetadata metadata) {
        return new FileMetadataResponse(
                metadata.getId(),
                metadata.getInstituteId(),
                metadata.getCourseId(),
                metadata.getBatchId(),
                metadata.getUploadedBy(),
                metadata.getOriginalFileName(),
                metadata.getStorageKey(),
                metadata.getMimeType(),
                metadata.getSize(),
                metadata.getUploadedAt());
    }
}
