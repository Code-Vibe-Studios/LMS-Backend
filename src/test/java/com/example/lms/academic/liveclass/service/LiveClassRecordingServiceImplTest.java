package com.example.lms.academic.liveclass.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.academic.liveclass.dto.RecordingFinalizedRequest;
import com.example.lms.academic.liveclass.dto.RecordingResponse;
import com.example.lms.academic.liveclass.dto.RecordingStatusUpdateRequest;
import com.example.lms.academic.liveclass.dto.RecordingStatusUpdateResponse;
import com.example.lms.academic.liveclass.dto.RecordingUploadInitRequest;
import com.example.lms.academic.liveclass.dto.RecordingUploadInitResponse;
import com.example.lms.academic.liveclass.entity.LiveClassRecording;
import com.example.lms.academic.liveclass.entity.LiveClassSession;
import com.example.lms.academic.liveclass.enums.LiveClassProvider;
import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import com.example.lms.academic.liveclass.enums.LiveClassStatus;
import com.example.lms.academic.liveclass.mapper.LiveClassMapper;
import com.example.lms.academic.liveclass.repository.LiveClassRecordingRepository;
import com.example.lms.academic.liveclass.repository.LiveClassSessionRepository;
import com.example.lms.common.enums.CourseStatus;
import com.example.lms.common.enums.Status;
import com.example.lms.institute.entity.Institute;
import com.example.lms.notification.email.EmailNotificationService;
import com.example.lms.storage.dto.PresignedUploadUrlResponse;
import com.example.lms.storage.dto.StorageObjectMetadata;
import com.example.lms.storage.enums.StorageProviderType;
import com.example.lms.storage.service.FileMetadataService;
import com.example.lms.storage.service.StorageObjectKeyValidator;
import com.example.lms.storage.service.StorageService;
import com.example.lms.user.entity.User;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LiveClassRecordingServiceImplTest {

    @Mock
    private LiveClassRecordingRepository liveClassRecordingRepository;

    @Mock
    private LiveClassSessionRepository liveClassSessionRepository;

    @Mock
    private BatchStudentRepository batchStudentRepository;

    @Mock
    private LiveClassAuthorizationService authorizationService;

    @Mock
    private LiveClassMapper liveClassMapper;

    @Mock
    private StorageService storageService;

    @Mock
    private FileMetadataService fileMetadataService;

    @Mock
    private StorageObjectKeyValidator storageObjectKeyValidator;

    @Mock
    private JitsiRecordingSupportService jitsiRecordingSupportService;

    @Mock
    private EmailNotificationService emailNotificationService;

    @InjectMocks
    private LiveClassRecordingServiceImpl liveClassRecordingService;

    @Test
    void shouldPrepareRecordingUploadTargetForManagedSession() {
        LiveClassSession session = session();
        RecordingUploadInitRequest request = new RecordingUploadInitRequest(
                session.getId(),
                session.getRoomName(),
                "physics-revision.mp4",
                "video/mp4",
                true
        );
        PresignedUploadUrlResponse uploadUrlResponse = new PresignedUploadUrlResponse(
                "https://upload.example.com/recording",
                "PUT",
                Map.of("Content-Type", "video/mp4"),
                900,
                Instant.parse("2026-04-23T13:00:00Z")
        );

        when(liveClassSessionRepository.findByRoomName(session.getRoomName())).thenReturn(Optional.of(session));
        when(jitsiRecordingSupportService.isManagedRecordingSupported(session.getJitsiDomain())).thenReturn(true);
        when(storageService.buildSessionRecordingObjectKey(1L, 10L, 20L, 99L, "physics-revision.mp4"))
                .thenReturn("institutes/1/courses/10/batches/20/sessions/99/recordings/physics-revision.mp4");
        when(storageService.generatePresignedUploadUrl(
                "institutes/1/courses/10/batches/20/sessions/99/recordings/physics-revision.mp4",
                "video/mp4"))
                .thenReturn(uploadUrlResponse);
        when(storageService.getBucketName()).thenReturn("lms");
        when(liveClassSessionRepository.save(any(LiveClassSession.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RecordingUploadInitResponse response = liveClassRecordingService.prepareRecordingUpload(request);

        assertThat(response.bucketName()).isEqualTo("lms");
        assertThat(response.objectKey()).isEqualTo("institutes/1/courses/10/batches/20/sessions/99/recordings/physics-revision.mp4");
        assertThat(response.upload().url()).isEqualTo("https://upload.example.com/recording");
        assertThat(response.statusCallbackPath()).isEqualTo("/api/v1/internal/jitsi/recordings/status");
        assertThat(response.finalizeCallbackPath()).isEqualTo("/api/v1/internal/jitsi/recordings/finalize");
        assertThat(response.apiKeyHeaderName()).isEqualTo("X-INTERNAL-API-KEY");
        assertThat(session.getRecordingStatus()).isEqualTo(LiveClassRecordingStatus.PROCESSING);
        assertThat(session.getRecordingProgressPercent()).isZero();
        assertThat(session.getRecordingStatusMessage()).isEqualTo("Recording upload initialized successfully.");
    }

    @Test
    void shouldUpdateRecordingProcessingStatusWithEtaAndProgress() {
        LiveClassSession session = session();
        Instant processingStartedAt = Instant.parse("2026-04-23T12:00:00Z");
        Instant estimatedAvailableAt = Instant.now().plusSeconds(420);
        RecordingStatusUpdateRequest request = new RecordingStatusUpdateRequest(
                session.getId(),
                session.getRoomName(),
                LiveClassRecordingStatus.PROCESSING,
                processingStartedAt,
                estimatedAvailableAt,
                35,
                "Jibri upload complete. Transcoding in progress.",
                null
        );

        when(liveClassSessionRepository.findByRoomName(session.getRoomName())).thenReturn(Optional.of(session));
        when(jitsiRecordingSupportService.isManagedRecordingSupported(session.getJitsiDomain())).thenReturn(true);
        when(liveClassSessionRepository.save(any(LiveClassSession.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RecordingStatusUpdateResponse response = liveClassRecordingService.updateRecordingStatus(request);

        assertThat(response.status()).isEqualTo(LiveClassRecordingStatus.PROCESSING);
        assertThat(response.processingStartedAt()).isEqualTo(processingStartedAt);
        assertThat(response.estimatedAvailableAt()).isEqualTo(estimatedAvailableAt);
        assertThat(response.recordingProgressPercent()).isEqualTo(35);
        assertThat(response.statusMessage()).isEqualTo("Jibri upload complete. Transcoding in progress.");
        assertThat(response.availabilityEtaSeconds()).isNotNull().isGreaterThan(0L);
        assertThat(session.getRecordingFailureReason()).isNull();
    }

    @Test
    void shouldFinalizeRecordingAndMarkSessionAvailable() {
        LiveClassSession session = session();
        session.setRecordingStatus(LiveClassRecordingStatus.PROCESSING);
        session.setRecordingEstimatedAvailableAt(Instant.now().plusSeconds(600));
        session.setRecordingProgressPercent(80);
        session.setRecordingStatusMessage("Transcoding in progress.");
        LiveClassRecording recording = LiveClassRecording.builder().session(session).build();
        RecordingFinalizedRequest request = new RecordingFinalizedRequest(
                "jibri-session-99",
                session.getRoomName(),
                null,
                "institutes/1/courses/10/batches/20/sessions/99/recordings/physics-revision.mp4",
                "institutes/1/courses/10/batches/20/sessions/99/recordings/metadata.json",
                StorageProviderType.CLOUDFLARE_R2,
                734003200L,
                3540L,
                Instant.parse("2026-04-23T12:00:05Z"),
                Instant.parse("2026-04-23T13:00:12Z")
        );

        when(liveClassSessionRepository.findByRoomName(session.getRoomName())).thenReturn(Optional.of(session));
        when(jitsiRecordingSupportService.isManagedRecordingSupported(session.getJitsiDomain())).thenReturn(true);
        when(storageService.headObject(request.objectKey())).thenReturn(new StorageObjectMetadata(
                "etag-1",
                734003200L,
                "video/mp4",
                Instant.parse("2026-04-23T13:01:00Z")
        ));
        when(storageService.headObject(request.metadataObjectKey())).thenReturn(new StorageObjectMetadata(
                "etag-metadata",
                1024L,
                "application/json",
                Instant.parse("2026-04-23T13:01:00Z")
        ));
        when(storageService.getBucketName()).thenReturn("lms");
        when(liveClassRecordingRepository.findByExternalSessionId(request.sessionId())).thenReturn(Optional.empty());
        when(liveClassRecordingRepository.findBySessionIdAndInstituteId(session.getId(), session.getInstitute().getId()))
                .thenReturn(Optional.of(recording));
        when(liveClassRecordingRepository.save(any(LiveClassRecording.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(liveClassSessionRepository.save(any(LiveClassSession.class))).thenAnswer(invocation -> invocation.getArgument(0));
        User student = User.builder()
                .id(70L)
                .institute(session.getInstitute())
                .firstName("Student")
                .lastName("One")
                .email("student@codevibe.test")
                .status(Status.ACTIVE)
                .build();
        when(batchStudentRepository.findStudentsByBatchIdAndInstituteId(session.getBatch().getId(), session.getInstitute().getId()))
                .thenReturn(List.of(student));
        when(liveClassMapper.toRecordingResponse(any(LiveClassRecording.class))).thenReturn(new RecordingResponse(
                500L,
                session.getId(),
                session.getTitle(),
                session.getCourse().getId(),
                session.getCourse().getTitle(),
                session.getBatch().getId(),
                session.getBatch().getName(),
                "physics-revision.mp4",
                "video/mp4",
                734003200L,
                3540L,
                "etag-1",
                request.startedAt(),
                request.endedAt(),
                LiveClassRecordingStatus.AVAILABLE,
                true,
                Instant.parse("2026-04-23T13:01:05Z")
        ));

        RecordingResponse response = liveClassRecordingService.finalizeRecording(request);

        assertThat(response.processingStatus()).isEqualTo(LiveClassRecordingStatus.AVAILABLE);
        assertThat(session.getRecordingStatus()).isEqualTo(LiveClassRecordingStatus.AVAILABLE);
        assertThat(session.getRecordingEstimatedAvailableAt()).isNull();
        assertThat(session.getRecordingProgressPercent()).isEqualTo(100);
        assertThat(session.getRecordingStatusMessage()).isEqualTo("Recording is available for playback.");
        assertThat(session.getRecordingFailureReason()).isNull();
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
        verify(emailNotificationService).notifyRecordingAvailable(session, recording, List.of(student));
    }

    private LiveClassSession session() {
        Institute institute = Institute.builder()
                .id(1L)
                .name("Code Vibe Institute")
                .code("CVI001")
                .email("contact@codevibe.test")
                .phone("9999999999")
                .address("Hyderabad")
                .status(Status.ACTIVE)
                .build();

        Course course = Course.builder()
                .id(10L)
                .institute(institute)
                .title("Physics")
                .description("Physics description")
                .category("Science")
                .status(CourseStatus.PUBLISHED)
                .build();

        Batch batch = Batch.builder()
                .id(20L)
                .institute(institute)
                .course(course)
                .name("Batch A")
                .startDate(LocalDate.parse("2026-04-01"))
                .endDate(LocalDate.parse("2026-06-30"))
                .status(Status.ACTIVE)
                .build();

        User teacher = User.builder()
                .id(30L)
                .institute(institute)
                .firstName("Priya")
                .lastName("Teacher")
                .email("priya@codevibe.test")
                .phone("9000000001")
                .role(com.example.lms.common.enums.RoleType.TEACHER)
                .status(Status.ACTIVE)
                .build();

        User admin = User.builder()
                .id(40L)
                .institute(institute)
                .firstName("Anita")
                .lastName("Admin")
                .email("anita@codevibe.test")
                .phone("9000000002")
                .role(com.example.lms.common.enums.RoleType.INSTITUTE_ADMIN)
                .status(Status.ACTIVE)
                .build();

        return LiveClassSession.builder()
                .id(99L)
                .institute(institute)
                .course(course)
                .batch(batch)
                .hostTeacher(teacher)
                .createdByAdmin(admin)
                .title("Physics Revision")
                .provider(LiveClassProvider.JITSI)
                .jitsiDomain("jitsi.example.com")
                .roomName("lms-1-20-room")
                .scheduledStartAt(Instant.parse("2026-04-23T12:00:00Z"))
                .scheduledEndAt(Instant.parse("2026-04-23T13:00:00Z"))
                .actualStartAt(Instant.parse("2026-04-23T12:00:05Z"))
                .actualEndAt(Instant.parse("2026-04-23T13:00:12Z"))
                .status(LiveClassStatus.COMPLETED)
                .recordingStatus(LiveClassRecordingStatus.PROCESSING)
                .autoRecordEnabled(true)
                .attendanceRequired(true)
                .build();
    }
}
