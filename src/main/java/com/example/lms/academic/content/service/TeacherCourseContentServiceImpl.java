package com.example.lms.academic.content.service;

import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.repository.BatchRepository;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.content.dto.CompleteUploadRequest;
import com.example.lms.academic.content.dto.CourseContentListResponse;
import com.example.lms.academic.content.dto.CourseContentResponse;
import com.example.lms.academic.content.dto.ReorderCourseContentRequest;
import com.example.lms.academic.content.dto.ReorderCourseContentItemRequest;
import com.example.lms.academic.content.dto.UpdateCourseContentRequest;
import com.example.lms.academic.content.dto.UploadInitRequest;
import com.example.lms.academic.content.dto.UploadInitResponse;
import com.example.lms.academic.content.entity.CourseContent;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import com.example.lms.academic.content.mapper.CourseContentMapper;
import com.example.lms.academic.content.repository.CourseContentRepository;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.academic.course.repository.CourseRepository;
import com.example.lms.common.exception.InvalidBatchMappingException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.notification.email.EmailNotificationService;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.storage.dto.StorageObjectMetadata;
import com.example.lms.storage.enums.StorageProviderType;
import com.example.lms.storage.service.FileMetadataService;
import com.example.lms.storage.service.StorageObjectKeyValidator;
import com.example.lms.storage.service.StorageService;
import com.example.lms.user.entity.User;
import com.example.lms.user.repository.UserRepository;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class TeacherCourseContentServiceImpl implements TeacherCourseContentService {

    private final CourseContentRepository courseContentRepository;
    private final CourseRepository courseRepository;
    private final BatchRepository batchRepository;
    private final UserRepository userRepository;
    private final CourseContentMapper courseContentMapper;
    private final CourseContentAuthorizationService authorizationService;
    private final CourseContentValidationService validationService;
    private final StorageService storageService;
    private final FileMetadataService fileMetadataService;
    private final StorageObjectKeyValidator storageObjectKeyValidator;
    private final BatchStudentRepository batchStudentRepository;
    private final EmailNotificationService emailNotificationService;

    @Override
    public UploadInitResponse initializeUpload(AuthenticatedUser currentUser, UploadInitRequest request) {
        authorizationService.validateTeacherRole(currentUser);
        CourseContentType resolvedContentType = validationService.validateUploadInitRequest(request);
        String normalizedMimeType = validationService.normalizeMimeType(request.mimeType());
        Integer orderIndex = request.orderIndex() == null ? 0 : request.orderIndex();
        CourseContentStatus initialStatus = request.status() == null ? CourseContentStatus.DRAFT : request.status();

        Course course = getCourse(currentUser.instituteId(), request.courseId());
        Batch batch = getBatch(currentUser.instituteId(), request.batchId());
        validateBatchCourseMapping(batch, course);
        authorizationService.validateTeacherAssignedToBatch(batch.getId(), currentUser.id(), currentUser.instituteId());

        User uploader = getUser(currentUser.id());
        CourseContent content = CourseContent.builder()
                .institute(batch.getInstitute())
                .course(course)
                .batch(batch)
                .title(request.title().trim())
                .description(normalizeOptionalText(request.description()))
                .contentType(resolvedContentType)
                .originalFileName(request.originalFileName().trim())
                .contentTypeMime(normalizedMimeType)
                .fileSize(request.fileSize())
                .storageProvider(StorageProviderType.R2)
                .storageBucket(storageService.getBucketName())
                .orderIndex(orderIndex)
                .status(initialStatus)
                .uploadCompleted(false)
                .uploadedByUser(uploader)
                .deleted(false)
                .build();

        CourseContent savedContent = courseContentRepository.saveAndFlush(content);
        String objectKey = storageService.buildObjectKey(
                batch.getInstitute().getId(),
                course.getId(),
                batch.getId(),
                savedContent.getId(),
                request.originalFileName()
        );
        storageObjectKeyValidator.validateCourseContentKey(
                objectKey,
                batch.getInstitute().getId(),
                course.getId(),
                batch.getId(),
                savedContent.getId());
        savedContent.setObjectKey(objectKey);
        savedContent.setFileName(extractStoredFileName(objectKey));
        savedContent.setPublicUrl(storageService.buildPublicUrl(objectKey));
        savedContent = courseContentRepository.saveAndFlush(savedContent);

        var presignedUpload = storageService.generatePresignedUploadUrl(objectKey, savedContent.getContentTypeMime());
        log.info(
                "Initialized content upload contentId={} instituteId={} courseId={} batchId={} teacherId={} status={} uploadCompleted={}",
                savedContent.getId(),
                batch.getInstitute().getId(),
                course.getId(),
                batch.getId(),
                currentUser.id(),
                savedContent.getStatus(),
                savedContent.isUploadCompleted());

        return new UploadInitResponse(
                savedContent.getId(),
                objectKey,
                presignedUpload.url(),
                presignedUpload.requiredHeaders(),
                presignedUpload.expirySeconds()
        );
    }

    @Override
    public CourseContentResponse completeUpload(AuthenticatedUser currentUser, Long contentId, CompleteUploadRequest request) {
        authorizationService.validateTeacherRole(currentUser);
        CourseContent content = authorizationService.validateTeacherCanManageContent(
                contentId,
                currentUser.id(),
                currentUser.instituteId());
        authorizationService.validateUploadOwnership(currentUser, content);
        validationService.validateReadyForUploadCompletion(content);

        log.info(
                "Completing content upload contentId={} instituteId={} courseId={} batchId={} teacherId={} statusBefore={} objectKey={}",
                contentId,
                content.getInstitute().getId(),
                content.getCourse().getId(),
                content.getBatch().getId(),
                currentUser.id(),
                content.getStatus(),
                content.getObjectKey());

        StorageObjectMetadata objectMetadata;
        try {
            storageObjectKeyValidator.validateCourseContentKey(
                    content.getObjectKey(),
                    content.getInstitute().getId(),
                    content.getCourse().getId(),
                    content.getBatch().getId(),
                    content.getId());
            objectMetadata = storageService.headObject(content.getObjectKey());
        } catch (RuntimeException exception) {
            log.error("Failed to inspect uploaded object contentId={} objectKey={} teacherId={}",
                    contentId, content.getObjectKey(), currentUser.id(), exception);
            throw exception;
        }

        validationService.validateUploadConfirmationMetadata(content, objectMetadata.contentLength(), objectMetadata.contentType());

        content.setUploadCompleted(true);
        content.setObjectKey(content.getObjectKey());
        content.setFileName(extractStoredFileName(content.getObjectKey()));
        content.setOriginalFileName(content.getOriginalFileName().trim());
        if (objectMetadata.contentLength() != null) {
            content.setFileSize(objectMetadata.contentLength());
        }
        if (StringUtils.hasText(objectMetadata.contentType())) {
            String normalizedMimeType = validationService.normalizeMimeType(objectMetadata.contentType());
            content.setContentTypeMime(normalizedMimeType);
            content.setContentType(validationService.resolveContentType(normalizedMimeType));
        }
        content.setDurationSeconds(request.durationSeconds());
        content.setThumbnailUrl(normalizeOptionalText(request.thumbnailUrl()));
        if (content.getStatus() == null) {
            content.setStatus(CourseContentStatus.DRAFT);
        }

        CourseContent savedContent = courseContentRepository.saveAndFlush(content);
        fileMetadataService.upsert(
                savedContent.getInstitute().getId(),
                savedContent.getCourse().getId(),
                savedContent.getBatch().getId(),
                savedContent.getUploadedByUser().getId(),
                savedContent.getOriginalFileName(),
                savedContent.getObjectKey(),
                savedContent.getContentTypeMime(),
                savedContent.getFileSize(),
                java.time.Instant.now());
        log.info(
                "Completed content upload contentId={} instituteId={} courseId={} batchId={} teacherId={} statusAfter={} uploadCompleted={} fileSize={} mimeType={}",
                contentId,
                savedContent.getInstitute().getId(),
                savedContent.getCourse().getId(),
                savedContent.getBatch().getId(),
                currentUser.id(),
                savedContent.getStatus(),
                savedContent.isUploadCompleted(),
                savedContent.getFileSize(),
                savedContent.getContentTypeMime());
        notifyStudentsIfContentAvailable(savedContent, true);
        return courseContentMapper.toResponse(savedContent);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseContentListResponse getContents(
            AuthenticatedUser currentUser,
            Long batchId,
            Long courseId,
            CourseContentStatus status,
            CourseContentType contentType,
            Long uploadedBy,
            String title,
            int page,
            int size) {
        authorizationService.validateTeacherRole(currentUser);
        if (courseId != null) {
            getCourse(currentUser.instituteId(), courseId);
        }
        if (batchId != null) {
            Batch batch = getBatch(currentUser.instituteId(), batchId);
            if (courseId != null) {
                validateBatchCourseMapping(batch, getCourse(currentUser.instituteId(), courseId));
            }
            authorizationService.validateTeacherAssignedToBatch(batchId, currentUser.id(), currentUser.instituteId());
        }

        var pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Order.asc("orderIndex"), Sort.Order.desc("createdAt"))
        );
        String titleSearch = normalizeSearch(title);
        log.info(
                "Fetching teacher content list teacherId={} instituteId={} batchId={} courseId={} status={} contentType={} uploadedBy={} titleSearch={}",
                currentUser.id(),
                currentUser.instituteId(),
                batchId,
                courseId,
                status,
                contentType,
                uploadedBy,
                titleSearch);

        var result = courseContentRepository.findTeacherVisibleContent(
                currentUser.instituteId(),
                currentUser.id(),
                batchId,
                courseId,
                status,
                contentType,
                uploadedBy,
                titleSearch,
                CourseContentType.OTHER,
                pageable
        );
        log.info("Teacher content list result teacherId={} count={} totalElements={}",
                currentUser.id(), result.getNumberOfElements(), result.getTotalElements());
        return courseContentMapper.toListResponse(result, Collections.emptyMap());
    }

    @Override
    @Transactional(readOnly = true)
    public CourseContentResponse getContent(AuthenticatedUser currentUser, Long contentId) {
        authorizationService.validateTeacherRole(currentUser);
        CourseContent content = authorizationService.validateTeacherCanViewContent(
                contentId,
                currentUser.id(),
                currentUser.instituteId());
        return courseContentMapper.toResponse(content);
    }

    @Override
    public CourseContentResponse updateContent(AuthenticatedUser currentUser, Long contentId, UpdateCourseContentRequest request) {
        authorizationService.validateTeacherRole(currentUser);
        CourseContent content = authorizationService.validateTeacherCanManageContent(
                contentId,
                currentUser.id(),
                currentUser.instituteId());
        validationService.validateUpdateRequest(content, request);
        validationService.validateStatusTransition(content, request.status());
        CourseContentStatus previousStatus = content.getStatus();

        content.setTitle(request.title().trim());
        content.setDescription(normalizeOptionalText(request.description()));
        content.setDurationSeconds(request.durationSeconds());
        content.setThumbnailUrl(normalizeOptionalText(request.thumbnailUrl()));
        content.setExternalUrl(normalizeOptionalText(request.externalUrl()));
        content.setOrderIndex(request.orderIndex());
        content.setStatus(request.status());

        log.info("Updated content metadata contentId={} teacherId={}", contentId, currentUser.id());
        CourseContent savedContent = courseContentRepository.save(content);
        notifyStudentsIfPublishedNow(savedContent, previousStatus);
        return courseContentMapper.toResponse(savedContent);
    }

    @Override
    public Long deleteContent(AuthenticatedUser currentUser, Long contentId) {
        authorizationService.validateTeacherRole(currentUser);
        CourseContent content = authorizationService.validateTeacherCanManageContent(
                contentId,
                currentUser.id(),
                currentUser.instituteId());
        content.setDeleted(true);
        log.info("Soft deleted content contentId={} teacherId={}", contentId, currentUser.id());
        courseContentRepository.save(content);
        return content.getId();
    }

    @Override
    public CourseContentResponse updateStatus(AuthenticatedUser currentUser, Long contentId, CourseContentStatus status) {
        authorizationService.validateTeacherRole(currentUser);
        CourseContent content = authorizationService.validateTeacherCanManageContent(
                contentId,
                currentUser.id(),
                currentUser.instituteId());
        validationService.validateStatusTransition(content, status);
        CourseContentStatus previousStatus = content.getStatus();
        content.setStatus(status);
        log.info("Updated content status contentId={} status={} teacherId={}", contentId, status, currentUser.id());
        CourseContent savedContent = courseContentRepository.save(content);
        notifyStudentsIfPublishedNow(savedContent, previousStatus);
        return courseContentMapper.toResponse(savedContent);
    }

    @Override
    public List<CourseContentResponse> reorderContent(AuthenticatedUser currentUser, ReorderCourseContentRequest request) {
        authorizationService.validateTeacherRole(currentUser);
        Batch batch = getBatch(currentUser.instituteId(), request.batchId());
        authorizationService.validateTeacherAssignedToBatch(batch.getId(), currentUser.id(), currentUser.instituteId());
        validationService.validateReorderRequest(request);

        List<Long> contentIds = request.items().stream().map(ReorderCourseContentItemRequest::contentId).toList();
        List<CourseContent> contents = courseContentRepository.findAllByIdInAndDeletedFalse(contentIds);
        if (contents.size() != contentIds.size()) {
            throw new ResourceNotFoundException("One or more content items were not found");
        }

        Map<Long, Integer> orderIndexByContentId = request.items().stream()
                .collect(java.util.stream.Collectors.toMap(
                        ReorderCourseContentItemRequest::contentId,
                        ReorderCourseContentItemRequest::orderIndex
                ));

        contents.forEach(content -> {
            authorizationService.validateInstituteOwnership(currentUser, content.getInstitute().getId());
            authorizationService.validateTeacherAssignedToBatch(
                    content.getBatch().getId(),
                    currentUser.id(),
                    currentUser.instituteId());
            if (!content.getBatch().getId().equals(batch.getId())) {
                throw new InvalidBatchMappingException("Content does not belong to the requested batch: " + content.getId());
            }
            content.setOrderIndex(orderIndexByContentId.get(content.getId()));
        });

        List<CourseContent> savedContents = courseContentRepository.saveAll(contents);
        log.info("Reordered content batchId={} teacherId={} itemCount={}", batch.getId(), currentUser.id(), savedContents.size());
        return savedContents.stream()
                .sorted(Comparator.comparing(CourseContent::getOrderIndex).thenComparing(CourseContent::getId))
                .map(courseContentMapper::toResponse)
                .toList();
    }

    private Course getCourse(Long instituteId, Long courseId) {
        return courseRepository.findByIdAndInstitute_Id(courseId, instituteId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
    }

    private Batch getBatch(Long instituteId, Long batchId) {
        return batchRepository.findByIdAndInstitute_Id(batchId, instituteId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
    }

    private User getUser(Long userId) {
        return userRepository.findDetailedById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void validateBatchCourseMapping(Batch batch, Course course) {
        if (!batch.getCourse().getId().equals(course.getId())) {
            throw new InvalidBatchMappingException("Batch does not belong to the specified course");
        }
    }

    private String extractStoredFileName(String objectKey) {
        int lastSlash = objectKey.lastIndexOf('/');
        return lastSlash >= 0 ? objectKey.substring(lastSlash + 1) : objectKey;
    }

    private String normalizeSearch(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String normalizeOptionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private void notifyStudentsIfPublishedNow(CourseContent content, CourseContentStatus previousStatus) {
        notifyStudentsIfContentAvailable(content, previousStatus != CourseContentStatus.PUBLISHED);
    }

    private void notifyStudentsIfContentAvailable(CourseContent content, boolean newlyAvailable) {
        boolean studentVisible = content.isUploadCompleted() || content.getContentType() == CourseContentType.OTHER;
        if (!newlyAvailable || content.getStatus() != CourseContentStatus.PUBLISHED || !studentVisible) {
            return;
        }
        List<User> students = batchStudentRepository.findStudentsByBatchIdAndInstituteId(
                content.getBatch().getId(),
                content.getInstitute().getId()
        );
        emailNotificationService.notifyCourseContentAvailable(content, students);
    }
}
