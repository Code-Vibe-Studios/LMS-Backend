package com.example.lms.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.lms.academic.content.entity.CourseContent;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import com.example.lms.academic.content.repository.CourseContentRepository;
import com.example.lms.academic.content.service.CourseContentAuthorizationService;
import com.example.lms.academic.content.service.CourseContentValidationService;
import com.example.lms.academic.liveclass.repository.LiveClassRecordingRepository;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.batch.repository.BatchTeacherRepository;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.enums.Status;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.institute.entity.Institute;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.storage.dto.PresignedUploadUrlResponse;
import com.example.lms.storage.dto.StorageDownloadUrlRequest;
import com.example.lms.storage.dto.StorageUploadUrlRequest;
import com.example.lms.storage.enums.StorageResourceType;
import com.example.lms.storage.service.FileMetadataService;
import com.example.lms.storage.service.StorageAccessService;
import com.example.lms.storage.service.StorageObjectKeyValidator;
import com.example.lms.storage.service.StorageService;
import com.example.lms.user.entity.User;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StorageAccessServiceTest {

    @Mock
    private StorageService storageService;
    @Mock
    private FileMetadataService fileMetadataService;
    @Mock
    private CourseContentRepository courseContentRepository;
    @Mock
    private CourseContentAuthorizationService courseContentAuthorizationService;
    @Mock
    private CourseContentValidationService courseContentValidationService;
    @Mock
    private LiveClassRecordingRepository liveClassRecordingRepository;
    @Mock
    private BatchStudentRepository batchStudentRepository;
    @Mock
    private BatchTeacherRepository batchTeacherRepository;
    @Mock
    private StorageObjectKeyValidator storageObjectKeyValidator;

    @InjectMocks
    private StorageAccessService storageAccessService;

    private AuthenticatedUser teacherUser;
    private AuthenticatedUser studentUser;

    @BeforeEach
    void setUp() {
        teacherUser = new AuthenticatedUser(
                30L,
                1L,
                "teacher@codevibe.test",
                "password",
                RoleType.TEACHER,
                Status.ACTIVE,
                true);

        studentUser = new AuthenticatedUser(
                31L,
                1L,
                "student@codevibe.test",
                "password",
                RoleType.STUDENT,
                Status.ACTIVE,
                true);
    }

    @Test
    void generateCourseContentUploadUrlShouldReturnPresignedUrl() {
        CourseContent content = CourseContent.builder()
                .id(99L)
                .institute(Institute.builder().id(1L).build())
                .course(com.example.lms.academic.course.entity.Course.builder().id(10L).build())
                .batch(com.example.lms.academic.batch.entity.Batch.builder().id(20L).build())
                .uploadedByUser(User.builder().id(30L).build())
                .contentType(CourseContentType.VIDEO)
                .status(CourseContentStatus.DRAFT)
                .objectKey("institutes/1/courses/10/batches/20/content/99/week-1.mp4")
                .contentTypeMime("video/mp4")
                .fileSize(1024L)
                .build();

        when(courseContentAuthorizationService.validateTeacherCanManageContent(99L, teacherUser.id(), teacherUser.instituteId()))
                .thenReturn(content);
        when(courseContentValidationService.normalizeMimeType("video/mp4")).thenReturn("video/mp4");
        when(storageService.generatePresignedUploadUrl(content.getObjectKey(), "video/mp4"))
                .thenReturn(new PresignedUploadUrlResponse(
                        "https://signed-upload.example.com",
                        "PUT",
                        Map.of("Content-Type", "video/mp4"),
                        900,
                        Instant.parse("2026-05-17T08:00:00Z")));

        var response = storageAccessService.generateCourseContentUploadUrl(
                teacherUser,
                new StorageUploadUrlRequest(99L, "video/mp4", 1024L));

        assertThat(response.contentId()).isEqualTo(99L);
        assertThat(response.method()).isEqualTo("PUT");
        assertThat(response.requiredHeaders()).containsEntry("Content-Type", "video/mp4");
        verify(storageObjectKeyValidator).validateCourseContentKey(
                content.getObjectKey(),
                1L,
                10L,
                20L,
                99L);
    }

    @Test
    void generateDownloadUrlForStudentRecordingShouldFailWhenNoBatchAssignment() {
        when(batchStudentRepository.findAssignedBatchIds(studentUser.id(), studentUser.instituteId()))
                .thenReturn(List.of());

        assertThatThrownBy(() -> storageAccessService.generateDownloadUrl(
                studentUser,
                new StorageDownloadUrlRequest(StorageResourceType.LIVE_CLASS_RECORDING, 500L)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Recording not found");
    }
}
