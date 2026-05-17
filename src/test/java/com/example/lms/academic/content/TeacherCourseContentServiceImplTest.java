package com.example.lms.academic.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.repository.BatchRepository;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.content.dto.CompleteUploadRequest;
import com.example.lms.academic.content.dto.CourseContentResponse;
import com.example.lms.academic.content.dto.UploadInitRequest;
import com.example.lms.academic.content.dto.UploadInitResponse;
import com.example.lms.academic.content.entity.CourseContent;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import com.example.lms.academic.content.mapper.CourseContentMapper;
import com.example.lms.academic.content.repository.CourseContentRepository;
import com.example.lms.academic.content.service.CourseContentAuthorizationService;
import com.example.lms.academic.content.service.CourseContentValidationService;
import com.example.lms.academic.content.service.TeacherCourseContentServiceImpl;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.academic.course.repository.CourseRepository;
import com.example.lms.institute.entity.Institute;
import com.example.lms.notification.email.EmailNotificationService;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.storage.dto.PresignedUploadUrlResponse;
import com.example.lms.storage.dto.StorageObjectMetadata;
import com.example.lms.storage.service.FileMetadataService;
import com.example.lms.storage.service.StorageObjectKeyValidator;
import com.example.lms.storage.service.StorageService;
import com.example.lms.user.entity.User;
import com.example.lms.user.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TeacherCourseContentServiceImplTest {

    @Mock
    private CourseContentRepository courseContentRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private BatchRepository batchRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourseContentMapper courseContentMapper;

    @Mock
    private CourseContentAuthorizationService authorizationService;

    @Mock
    private CourseContentValidationService validationService;

    @Mock
    private StorageService storageService;

    @Mock
    private FileMetadataService fileMetadataService;

    @Mock
    private StorageObjectKeyValidator storageObjectKeyValidator;

    @Mock
    private BatchStudentRepository batchStudentRepository;

    @Mock
    private EmailNotificationService emailNotificationService;

    @InjectMocks
    private TeacherCourseContentServiceImpl teacherCourseContentService;

    @Captor
    private ArgumentCaptor<CourseContent> courseContentCaptor;

    private AuthenticatedUser teacherPrincipal;
    private Institute institute;
    private Course course;
    private Batch batch;
    private User uploader;

    @BeforeEach
    void setUp() {
        institute = Institute.builder()
                .id(1L)
                .name("ABC Institute")
                .code("ABC001")
                .email("contact@abc.com")
                .phone("9999999999")
                .address("Hyderabad")
                .build();

        course = Course.builder()
                .id(10L)
                .institute(institute)
                .title("Spring Boot Masterclass")
                .description("Course description")
                .category("Programming")
                .thumbnailUrl("https://cdn.example.com/course.png")
                .build();

        batch = Batch.builder()
                .id(20L)
                .institute(institute)
                .course(course)
                .name("Spring Boot April")
                .build();

        uploader = User.builder()
                .id(30L)
                .institute(institute)
                .firstName("Teacher")
                .lastName("One")
                .email("teacher1@abc.com")
                .build();

        teacherPrincipal = new AuthenticatedUser(
                30L,
                1L,
                "teacher1@abc.com",
                "encoded-password",
                com.example.lms.common.enums.RoleType.TEACHER,
                com.example.lms.common.enums.Status.ACTIVE,
                true
        );
    }

    @Test
    void initializeUploadShouldDefaultDraftAndOrderIndexWhenMissing() {
        UploadInitRequest request = new UploadInitRequest(
                batch.getId(),
                course.getId(),
                "Week 1 Recording",
                "Kickoff session",
                null,
                "week-1.mp4",
                "video/mp4",
                104857600L,
                null,
                null
        );

        CourseContent persistedContent = CourseContent.builder()
                .id(99L)
                .institute(institute)
                .course(course)
                .batch(batch)
                .title("Week 1 Recording")
                .contentType(CourseContentType.VIDEO)
                .originalFileName("week-1.mp4")
                .contentTypeMime("video/mp4")
                .fileSize(104857600L)
                .uploadedByUser(uploader)
                .build();

        when(courseRepository.findByIdAndInstitute_Id(course.getId(), institute.getId())).thenReturn(java.util.Optional.of(course));
        when(batchRepository.findByIdAndInstitute_Id(batch.getId(), institute.getId())).thenReturn(java.util.Optional.of(batch));
        when(userRepository.findDetailedById(uploader.getId())).thenReturn(java.util.Optional.of(uploader));
        when(validationService.validateUploadInitRequest(request)).thenReturn(CourseContentType.VIDEO);
        when(validationService.normalizeMimeType("video/mp4")).thenReturn("video/mp4");
        when(courseContentRepository.saveAndFlush(any(CourseContent.class))).thenReturn(persistedContent, persistedContent);
        when(storageService.getBucketName()).thenReturn("lms");
        when(storageService.buildObjectKey(institute.getId(), course.getId(), batch.getId(), persistedContent.getId(), "week-1.mp4"))
                .thenReturn("institutes/1/courses/10/batches/20/content/99/week-1.mp4");
        when(storageService.buildPublicUrl("institutes/1/courses/10/batches/20/content/99/week-1.mp4"))
                .thenReturn("https://cdn.example.com/institutes/1/courses/10/batches/20/content/99/week-1.mp4");
        when(storageService.generatePresignedUploadUrl("institutes/1/courses/10/batches/20/content/99/week-1.mp4", "video/mp4"))
                .thenReturn(new PresignedUploadUrlResponse(
                        "https://upload.example.com/institutes/1/courses/10/batches/20/content/99/week-1.mp4",
                        "PUT",
                        Map.of("Content-Type", "video/mp4"),
                        900,
                        Instant.parse("2026-04-04T10:15:30Z")
                ));

        UploadInitResponse response = teacherCourseContentService.initializeUpload(teacherPrincipal, request);

        verify(authorizationService).validateTeacherAssignedToBatch(batch.getId(), teacherPrincipal.id(), teacherPrincipal.instituteId());
        verify(courseContentRepository, times(2)).saveAndFlush(courseContentCaptor.capture());
        CourseContent initializedContent = courseContentCaptor.getAllValues().get(0);
        assertThat(initializedContent.getOrderIndex()).isEqualTo(0);
        assertThat(initializedContent.getStatus()).isEqualTo(CourseContentStatus.DRAFT);
        assertThat(initializedContent.getContentType()).isEqualTo(CourseContentType.VIDEO);
        assertThat(initializedContent.getContentTypeMime()).isEqualTo("video/mp4");
        assertThat(initializedContent.isUploadCompleted()).isFalse();
        assertThat(response.contentId()).isEqualTo(99L);
        assertThat(response.objectKey()).contains("week-1.mp4");
    }

    @Test
    void completeUploadShouldFinalizeMetadataAndPreservePublishedStatus() {
        CourseContent content = CourseContent.builder()
                .id(100L)
                .institute(institute)
                .course(course)
                .batch(batch)
                .title("Published Recording")
                .contentType(CourseContentType.VIDEO)
                .fileName("stale-name.mp4")
                .originalFileName("published.mp4")
                .contentTypeMime("video/mp4")
                .fileSize(500L)
                .objectKey("institutes/1/courses/10/batches/20/content/100/published.mp4")
                .status(CourseContentStatus.PUBLISHED)
                .uploadCompleted(false)
                .uploadedByUser(uploader)
                .build();

        when(authorizationService.validateTeacherCanManageContent(content.getId(), teacherPrincipal.id(), teacherPrincipal.instituteId()))
                .thenReturn(content);
        doNothing().when(authorizationService).validateUploadOwnership(teacherPrincipal, content);
        doNothing().when(validationService).validateReadyForUploadCompletion(content);
        when(storageService.headObject(content.getObjectKey()))
                .thenReturn(new StorageObjectMetadata(
                        "etag-1",
                        104857600L,
                        "video/mp4",
                        Instant.parse("2026-04-04T10:16:00Z")
                ));
        when(validationService.normalizeMimeType("video/mp4")).thenReturn("video/mp4");
        when(validationService.resolveContentType("video/mp4")).thenReturn(CourseContentType.VIDEO);
        when(courseContentRepository.saveAndFlush(any(CourseContent.class))).thenAnswer(invocation -> invocation.getArgument(0, CourseContent.class));
        User student = User.builder()
                .id(40L)
                .institute(institute)
                .firstName("Student")
                .lastName("One")
                .email("student1@abc.com")
                .build();
        when(batchStudentRepository.findStudentsByBatchIdAndInstituteId(batch.getId(), institute.getId()))
                .thenReturn(List.of(student));
        when(courseContentMapper.toResponse(any(CourseContent.class))).thenReturn(new CourseContentResponse(
                content.getId(),
                course.getId(),
                course.getTitle(),
                batch.getId(),
                batch.getName(),
                content.getTitle(),
                null,
                content.getContentType(),
                "published.mp4",
                content.getOriginalFileName(),
                "video/mp4",
                104857600L,
                null,
                1800L,
                "https://cdn.example.com/thumb.jpg",
                null,
                0,
                CourseContentStatus.PUBLISHED,
                true,
                uploader.getId(),
                "Teacher One",
                null,
                null,
                null,
                Instant.parse("2026-04-04T10:00:00Z"),
                Instant.parse("2026-04-04T10:16:00Z")
        ));

        CourseContentResponse response = teacherCourseContentService.completeUpload(
                teacherPrincipal,
                content.getId(),
                new CompleteUploadRequest(1800L, "https://cdn.example.com/thumb.jpg")
        );

        verify(validationService).validateUploadConfirmationMetadata(content, 104857600L, "video/mp4");
        verify(courseContentRepository).saveAndFlush(courseContentCaptor.capture());
        CourseContent finalizedContent = courseContentCaptor.getValue();
        assertThat(finalizedContent.isUploadCompleted()).isTrue();
        assertThat(finalizedContent.getFileName()).isEqualTo("published.mp4");
        assertThat(finalizedContent.getFileSize()).isEqualTo(104857600L);
        assertThat(finalizedContent.getContentType()).isEqualTo(CourseContentType.VIDEO);
        assertThat(finalizedContent.getContentTypeMime()).isEqualTo("video/mp4");
        assertThat(finalizedContent.getStatus()).isEqualTo(CourseContentStatus.PUBLISHED);
        assertThat(response.uploadCompleted()).isTrue();
        assertThat(response.status()).isEqualTo(CourseContentStatus.PUBLISHED);
        verify(fileMetadataService).upsert(
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong(),
                anyString(),
                anyString(),
                anyString(),
                anyLong(),
                any(Instant.class));
        verify(emailNotificationService).notifyCourseContentAvailable(finalizedContent, List.of(student));
    }
}
