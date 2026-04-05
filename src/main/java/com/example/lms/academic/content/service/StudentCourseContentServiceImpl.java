package com.example.lms.academic.content.service;

import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.repository.BatchRepository;
import com.example.lms.academic.content.dto.CourseContentListResponse;
import com.example.lms.academic.content.dto.CourseContentResponse;
import com.example.lms.academic.content.dto.StudentContentAccessUrlResponse;
import com.example.lms.academic.content.dto.UpdateProgressRequest;
import com.example.lms.academic.content.entity.CourseContent;
import com.example.lms.academic.content.entity.StudentContentProgress;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import com.example.lms.academic.content.mapper.CourseContentMapper;
import com.example.lms.academic.content.repository.CourseContentRepository;
import com.example.lms.academic.content.repository.StudentContentProgressRepository;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.academic.course.repository.CourseRepository;
import com.example.lms.common.exception.InvalidBatchMappingException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.storage.service.StorageService;
import com.example.lms.user.entity.User;
import com.example.lms.user.repository.UserRepository;
import java.time.Instant;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class StudentCourseContentServiceImpl implements StudentCourseContentService {

    private final CourseContentRepository courseContentRepository;
    private final StudentContentProgressRepository studentContentProgressRepository;
    private final BatchRepository batchRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final CourseContentMapper courseContentMapper;
    private final CourseContentAuthorizationService authorizationService;
    private final StorageService storageService;

    @Override
    @Transactional(readOnly = true)
    public CourseContentListResponse getContents(
            AuthenticatedUser currentUser,
            Long batchId,
            Long courseId,
            String title,
            int page,
            int size) {
        authorizationService.validateStudentRole(currentUser);
        if (courseId != null) {
            getCourse(currentUser.instituteId(), courseId);
        }
        if (batchId != null) {
            Batch batch = getBatch(currentUser.instituteId(), batchId);
            if (courseId != null) {
                validateBatchCourseMapping(batch, getCourse(currentUser.instituteId(), courseId));
            }
            authorizationService.validateStudentAssignedToBatch(batch.getId(), currentUser.id(), currentUser.instituteId());
        }

        var pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Order.asc("orderIndex"), Sort.Order.desc("createdAt"))
        );
        String titleSearch = normalizeSearch(title);
        log.info(
                "Fetching student content list studentId={} instituteId={} batchId={} courseId={} titleSearch={}",
                currentUser.id(),
                currentUser.instituteId(),
                batchId,
                courseId,
                titleSearch);

        var result = courseContentRepository.findStudentVisibleContent(
                currentUser.instituteId(),
                currentUser.id(),
                batchId,
                courseId,
                titleSearch,
                CourseContentStatus.PUBLISHED,
                CourseContentType.OTHER,
                pageable
        );
        log.info("Student content list result studentId={} count={} totalElements={}",
                currentUser.id(), result.getNumberOfElements(), result.getTotalElements());

        Map<Long, StudentContentProgress> progressByContentId;
        if (result.getContent().isEmpty()) {
            progressByContentId = Map.of();
        } else {
            progressByContentId = studentContentProgressRepository
                    .findAllByStudent_IdAndContent_IdInAndInstitute_Id(
                            currentUser.id(),
                            result.getContent().stream().map(CourseContent::getId).toList(),
                            currentUser.instituteId()
                    )
                    .stream()
                    .collect(Collectors.toMap(progress -> progress.getContent().getId(), Function.identity()));
        }

        return courseContentMapper.toListResponse(result, progressByContentId);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseContentResponse getContent(AuthenticatedUser currentUser, Long contentId) {
        authorizationService.validateStudentRole(currentUser);
        CourseContent content = authorizationService.validateStudentCanViewContent(
                contentId,
                currentUser.id(),
                currentUser.instituteId());
        StudentContentProgress progress = studentContentProgressRepository
                .findByStudent_IdAndContent_IdAndInstitute_Id(currentUser.id(), contentId, currentUser.instituteId())
                .orElse(null);
        return courseContentMapper.toResponse(content, progress);
    }

    @Override
    public StudentContentAccessUrlResponse generateAccessUrl(AuthenticatedUser currentUser, Long contentId) {
        authorizationService.validateStudentRole(currentUser);
        CourseContent content = authorizationService.validateStudentCanViewContent(
                contentId,
                currentUser.id(),
                currentUser.instituteId());
        var presignedDownload = storageService.generatePresignedDownloadUrl(content.getObjectKey(), content.getOriginalFileName());
        log.info("Generated access URL for contentId={} studentId={}", contentId, currentUser.id());
        return new StudentContentAccessUrlResponse(
                contentId,
                presignedDownload.url(),
                presignedDownload.expirySeconds(),
                presignedDownload.expiresAt()
        );
    }

    @Override
    public CourseContentResponse updateProgress(AuthenticatedUser currentUser, Long contentId, UpdateProgressRequest request) {
        authorizationService.validateStudentRole(currentUser);
        CourseContent content = authorizationService.validateStudentCanViewContent(
                contentId,
                currentUser.id(),
                currentUser.instituteId());
        User student = getStudent(currentUser.id());

        StudentContentProgress progress = studentContentProgressRepository
                .findByStudent_IdAndContent_IdAndInstitute_Id(currentUser.id(), contentId, currentUser.instituteId())
                .orElseGet(() -> StudentContentProgress.builder()
                        .institute(content.getInstitute())
                        .student(student)
                        .content(content)
                        .progressPercent(0)
                        .completed(false)
                        .lastAccessedAt(Instant.now())
                        .build());

        int updatedPercent = Math.max(progress.getProgressPercent(), request.progressPercent());
        progress.setProgressPercent(updatedPercent);
        progress.setCompleted(progress.isCompleted() || updatedPercent == 100);
        progress.setLastAccessedAt(Instant.now());

        StudentContentProgress savedProgress = studentContentProgressRepository.save(progress);
        log.info("Updated content progress contentId={} studentId={} progress={}", contentId, currentUser.id(), updatedPercent);
        return courseContentMapper.toResponse(content, savedProgress);
    }

    private Batch getBatch(Long instituteId, Long batchId) {
        return batchRepository.findByIdAndInstitute_Id(batchId, instituteId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
    }

    private Course getCourse(Long instituteId, Long courseId) {
        return courseRepository.findByIdAndInstitute_Id(courseId, instituteId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
    }

    private User getStudent(Long userId) {
        return userRepository.findDetailedById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void validateBatchCourseMapping(Batch batch, Course course) {
        if (!batch.getCourse().getId().equals(course.getId())) {
            throw new InvalidBatchMappingException("Batch does not belong to the specified course");
        }
    }

    private String normalizeSearch(String value) {
        return org.springframework.util.StringUtils.hasText(value) ? value.trim() : null;
    }
}
