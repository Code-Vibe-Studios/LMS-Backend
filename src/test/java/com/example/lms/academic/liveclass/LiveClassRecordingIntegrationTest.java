package com.example.lms.academic.liveclass;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.entity.BatchStudent;
import com.example.lms.academic.batch.entity.BatchTeacher;
import com.example.lms.academic.batch.repository.BatchRepository;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.batch.repository.BatchTeacherRepository;
import com.example.lms.LmsApplication;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.academic.course.repository.CourseRepository;
import com.example.lms.academic.liveclass.entity.LiveClassRecording;
import com.example.lms.academic.liveclass.entity.LiveClassSession;
import com.example.lms.academic.liveclass.enums.LiveClassProvider;
import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import com.example.lms.academic.liveclass.enums.LiveClassStatus;
import com.example.lms.academic.liveclass.repository.LiveClassRecordingRepository;
import com.example.lms.academic.liveclass.repository.LiveClassSessionRepository;
import com.example.lms.academic.liveclass.service.InternalJitsiRequestValidator;
import com.example.lms.common.enums.CourseStatus;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.enums.Status;
import com.example.lms.institute.entity.Institute;
import com.example.lms.institute.repository.InstituteRepository;
import com.example.lms.storage.dto.PresignedDownloadUrlResponse;
import com.example.lms.storage.dto.StorageObjectMetadata;
import com.example.lms.storage.enums.StorageProviderType;
import com.example.lms.storage.service.StorageService;
import com.example.lms.user.entity.User;
import com.example.lms.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = LmsApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class LiveClassRecordingIntegrationTest {

    private static final String INTERNAL_API_KEY = "test-live-class-secret";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InstituteRepository instituteRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private BatchRepository batchRepository;

    @Autowired
    private BatchStudentRepository batchStudentRepository;

    @Autowired
    private BatchTeacherRepository batchTeacherRepository;

    @Autowired
    private LiveClassSessionRepository liveClassSessionRepository;

    @Autowired
    private LiveClassRecordingRepository liveClassRecordingRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private StorageService storageService;

    private Institute institute;
    private User admin;
    private User teacher;
    private User assignedStudent;
    private User otherBatchStudent;
    private Course course;
    private Course otherCourse;
    private Batch batch;
    private Batch otherBatch;
    private LiveClassSession liveClass;
    private LiveClassSession otherBatchLiveClass;

    @BeforeEach
    void setUp() {
        institute = instituteRepository.save(institute("Code Vibe Institute", "CVI001", "contact@codevibe.test"));
        admin = userRepository.save(user(institute, "Anita", "Admin", "admin@codevibe.test", RoleType.INSTITUTE_ADMIN, "Admin@123"));
        teacher = userRepository.save(user(institute, "Priya", "Teacher", "teacher@codevibe.test", RoleType.TEACHER, "Teacher@123"));
        assignedStudent = userRepository.save(user(institute, "Sam", "Student", "student@codevibe.test", RoleType.STUDENT, "Student@123"));
        otherBatchStudent = userRepository.save(user(institute, "Maya", "Student", "other-student@codevibe.test", RoleType.STUDENT, "Student@123"));

        course = courseRepository.save(course(institute, "Physics"));
        otherCourse = courseRepository.save(course(institute, "Chemistry"));
        batch = batchRepository.save(batch(institute, course, "Physics April"));
        otherBatch = batchRepository.save(batch(institute, otherCourse, "Chemistry April"));

        batchTeacherRepository.save(batchTeacher(batch, teacher));
        batchTeacherRepository.save(batchTeacher(otherBatch, teacher));
        batchStudentRepository.save(batchStudent(batch, assignedStudent));
        batchStudentRepository.save(batchStudent(otherBatch, otherBatchStudent));

        liveClass = liveClass(batch, course, "Physics Revision");
        otherBatchLiveClass = liveClass(otherBatch, otherCourse, "Chemistry Revision");

        when(storageService.getBucketName()).thenReturn("lms");
        when(storageService.headObject(anyString()))
                .thenAnswer(invocation -> metadataFor(invocation.getArgument(0, String.class)));
        when(storageService.generatePresignedGetUrl(anyString(), anyString(), anyLong()))
                .thenAnswer(invocation -> new PresignedDownloadUrlResponse(
                        "https://signed.example.com/" + invocation.getArgument(0, String.class),
                        "GET",
                        Map.of(),
                        invocation.getArgument(2, Long.class),
                        Instant.parse("2026-04-23T13:10:00Z")
                ));
    }

    @Test
    void instituteAdminCanCreateLiveClassWithFrontendAliasPayload() throws Exception {
        String adminToken = loginAndGetToken("admin@codevibe.test", "Admin@123");

        String response = mockMvc.perform(post("/api/v1/institute-admin/live-classes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "courseId", course.getId(),
                                "batchId", batch.getId(),
                                "teacherId", teacher.getId(),
                                "title", "Alias Create Live Class",
                                "startTime", "2026-04-24T12:00:00Z",
                                "endTime", "2026-04-24T13:00:00Z",
                                "autoRecordingEnabled", true,
                                "attendanceRequired", true
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.data.recordingStatus").value("NOT_STARTED"))
                .andExpect(jsonPath("$.data.autoRecordEnabled").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode data = objectMapper.readTree(response).path("data");
        assertThat(data.path("roomName").asText()).isEqualTo("liveclass-" + data.path("id").asLong());
    }

    @Test
    void teacherStartsAutoRecordingEnabledLiveClassWithoutFalseRecordingStatus() throws Exception {
        LiveClassSession scheduledClass = liveClass(
                batch,
                course,
                "Auto Recording Start",
                LiveClassStatus.SCHEDULED,
                LiveClassRecordingStatus.NOT_STARTED,
                true);
        String teacherToken = loginAndGetToken("teacher@codevibe.test", "Teacher@123");

        mockMvc.perform(post("/api/v1/teacher/live-classes/{id}/start", scheduledClass.getId())
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("LIVE"))
                .andExpect(jsonPath("$.data.recordingStatus").value("NOT_STARTED"))
                .andExpect(jsonPath("$.data.autoRecordEnabled").value(true));

        LiveClassSession reloaded = liveClassSessionRepository.findDetailedById(scheduledClass.getId()).orElseThrow();
        assertThat(reloaded.getRoomName()).isEqualTo("liveclass-" + scheduledClass.getId());
        assertThat(reloaded.getRecordingStatus()).isEqualTo(LiveClassRecordingStatus.NOT_STARTED);

        mockMvc.perform(post("/api/v1/internal/jitsi/recordings/status")
                        .header(InternalJitsiRequestValidator.API_KEY_HEADER, INTERNAL_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "sessionId", scheduledClass.getId(),
                                "roomName", reloaded.getRoomName(),
                                "status", "RECORDING",
                                "recordingProgressPercent", 0,
                                "statusMessage", "Jibri recording started"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RECORDING"));

        LiveClassSession afterJibriStart = liveClassSessionRepository.findDetailedById(scheduledClass.getId())
                .orElseThrow();
        assertThat(afterJibriStart.getRecordingStatus()).isEqualTo(LiveClassRecordingStatus.RECORDING);
    }

    @Test
    void recordingStartedEventChangesStatusToRecording() throws Exception {
        LiveClassSession scheduledClass = liveClass(
                batch,
                course,
                "Teacher Recording Started Event",
                LiveClassStatus.SCHEDULED,
                LiveClassRecordingStatus.NOT_STARTED,
                true);
        String teacherToken = loginAndGetToken("teacher@codevibe.test", "Teacher@123");

        mockMvc.perform(post("/api/v1/teacher/live-classes/{id}/recording-events", scheduledClass.getId())
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "eventType", "RECORDING_STARTED",
                                "roomName", scheduledClass.getRoomName(),
                                "sessionId", "jibri-live-session-1"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("LIVE"))
                .andExpect(jsonPath("$.data.recordingStatus").value("RECORDING"));

        LiveClassSession reloaded = liveClassSessionRepository.findDetailedById(scheduledClass.getId())
                .orElseThrow();
        assertThat(reloaded.getRecordingStatus()).isEqualTo(LiveClassRecordingStatus.RECORDING);
        assertThat(reloaded.getRecordingStatusMessage()).isEqualTo("Jibri recording started.");
    }

    @Test
    void recordingStoppedEventChangesStatusToProcessing() throws Exception {
        LiveClassSession liveRecordingClass = liveClass(
                batch,
                course,
                "Teacher Recording Stopped Event",
                LiveClassStatus.LIVE,
                LiveClassRecordingStatus.RECORDING,
                true);
        String teacherToken = loginAndGetToken("teacher@codevibe.test", "Teacher@123");

        mockMvc.perform(post("/api/v1/teacher/live-classes/{id}/recording-events", liveRecordingClass.getId())
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "eventType", "RECORDING_STOPPED",
                                "roomName", liveRecordingClass.getRoomName(),
                                "sessionId", "jibri-live-session-1"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordingStatus").value("PROCESSING"));

        LiveClassSession reloaded = liveClassSessionRepository.findDetailedById(liveRecordingClass.getId())
                .orElseThrow();
        assertThat(reloaded.getRecordingStatus()).isEqualTo(LiveClassRecordingStatus.PROCESSING);
        assertThat(reloaded.getRecordingProgressPercent()).isZero();
    }

    @Test
    void teacherAndStudentPayloadUseSameRoomNameAndLmsReturnUrl() throws Exception {
        LiveClassSession scheduledClass = liveClass(
                batch,
                course,
                "Shared Room Payload",
                LiveClassStatus.SCHEDULED,
                LiveClassRecordingStatus.NOT_STARTED,
                true);
        String teacherToken = loginAndGetToken("teacher@codevibe.test", "Teacher@123");
        String studentToken = loginAndGetToken("student@codevibe.test", "Student@123");

        String teacherResponse = mockMvc.perform(get("/api/v1/teacher/live-classes/{id}/meeting-payload", scheduledClass.getId())
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordingEnabled").value(true))
                .andExpect(jsonPath("$.data.autoRecordingEnabled").value(true))
                .andExpect(jsonPath("$.data.recordingStatus").value("NOT_STARTED"))
                .andExpect(jsonPath("$.data.serverSideRecordingTriggerSupported").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String studentResponse = mockMvc.perform(get("/api/v1/student/live-classes/{id}/meeting-payload", scheduledClass.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode teacherPayload = objectMapper.readTree(teacherResponse).path("data");
        JsonNode studentPayload = objectMapper.readTree(studentResponse).path("data");
        assertThat(teacherPayload.path("roomName").asText()).isEqualTo("liveclass-" + scheduledClass.getId());
        assertThat(studentPayload.path("roomName").asText()).isEqualTo(teacherPayload.path("roomName").asText());
        assertThat(teacherPayload.path("returnUrl").asText())
                .isEqualTo("https://lms.test.example.com/teacher/live-classes/" + scheduledClass.getId())
                .doesNotContain("meet.lms.codevibestudios.com");
        assertThat(studentPayload.path("returnUrl").asText())
                .isEqualTo("https://lms.test.example.com/student/live-classes/" + scheduledClass.getId())
                .doesNotContain("meet.lms.codevibestudios.com");
    }

    @Test
    void validFinalizeCallbackCreatesRecording() throws Exception {
        String objectKey = finalizedObjectKey(liveClass, "jibri-session-1");

        mockMvc.perform(post("/api/v1/internal/jitsi/recordings/finalize")
                        .header(InternalJitsiRequestValidator.API_KEY_HEADER, INTERNAL_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(finalizeBody(liveClass, "jibri-session-1", objectKey))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.sessionId").value(liveClass.getId()))
                .andExpect(jsonPath("$.data.originalFileName").value("liveclass-" + liveClass.getId() + "_2026-04-26-17-45-26.mp4"))
                .andExpect(jsonPath("$.data.sizeBytes").value(734003200L))
                .andExpect(jsonPath("$.data.processingStatus").value("AVAILABLE"))
                .andExpect(jsonPath("$.data.objectKey").doesNotExist());

        LiveClassRecording recording = liveClassRecordingRepository
                .findBySessionIdAndInstituteId(liveClass.getId(), institute.getId())
                .orElseThrow();
        assertThat(recording.getExternalSessionId()).isEqualTo("jibri-session-1");
        assertThat(recording.getRoomName()).isEqualTo(liveClass.getRoomName());
        assertThat(recording.getObjectKey()).isEqualTo(objectKey);
        assertThat(recording.getMetadataObjectKey()).endsWith("metadata.json");
        assertThat(recording.getStorageProvider()).isEqualTo(StorageProviderType.CLOUDFLARE_R2);
        assertThat(recording.getProcessingStatus()).isEqualTo(LiveClassRecordingStatus.AVAILABLE);
        assertThat(recording.getLiveClassId()).isEqualTo(liveClass.getId());
        assertThat(recording.getInstituteId()).isEqualTo(institute.getId());
        assertThat(recording.getCourseId()).isEqualTo(course.getId());
        assertThat(recording.getBatchId()).isEqualTo(batch.getId());
        assertThat(recording.getTeacherId()).isEqualTo(teacher.getId());
        assertThat(recording.getAvailableAt()).isNotNull();

        LiveClassSession reloaded = liveClassSessionRepository.findDetailedById(liveClass.getId()).orElseThrow();
        assertThat(reloaded.getRecordingStatus()).isEqualTo(LiveClassRecordingStatus.AVAILABLE);
    }

    @Test
    void repeatedFinalizeCallbackIsIdempotent() throws Exception {
        String objectKey = recordingObjectKey(liveClass);
        Map<String, Object> body = finalizeBody(liveClass, "jibri-session-repeat", objectKey);

        mockMvc.perform(post("/api/v1/internal/jitsi/recordings/finalize")
                        .header(InternalJitsiRequestValidator.API_KEY_HEADER, INTERNAL_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/internal/jitsi/recordings/finalize")
                        .header(InternalJitsiRequestValidator.API_KEY_HEADER, INTERNAL_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk());

        assertThat(liveClassRecordingRepository.count()).isEqualTo(1);
        LiveClassRecording recording = liveClassRecordingRepository.findByExternalSessionId("jibri-session-repeat")
                .orElseThrow();
        assertThat(recording.getSession().getId()).isEqualTo(liveClass.getId());
    }

    @Test
    void invalidInternalApiKeyReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/v1/internal/jitsi/recordings/finalize")
                        .header(InternalJitsiRequestValidator.API_KEY_HEADER, "wrong-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(finalizeBody(
                                liveClass,
                                "jibri-session-bad-key",
                                recordingObjectKey(liveClass)))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void unknownRoomNameReturnsNotFound() throws Exception {
        Map<String, Object> body = Map.of(
                "sessionId", "jibri-session-unknown",
                "roomName", "liveclass-999999",
                "recordingUrl", "r2://lms/missing.mp4",
                "objectKey", "institutes/1/courses/1/batches/1/sessions/999999/recordings/lecture.mp4",
                "metadataObjectKey", "institutes/1/courses/1/batches/1/sessions/999999/recordings/metadata.json",
                "storageProvider", "CLOUDFLARE_R2",
                "fileSizeBytes", 734003200L,
                "durationSeconds", 3540L,
                "startedAt", "2026-04-23T12:00:05Z",
                "endedAt", "2026-04-23T13:00:12Z"
        );

        mockMvc.perform(post("/api/v1/internal/jitsi/recordings/finalize")
                        .header(InternalJitsiRequestValidator.API_KEY_HEADER, INTERNAL_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void missingObjectKeyMarksRecordingFailed() throws Exception {
        Map<String, Object> body = Map.of(
                "sessionId", "jibri-session-missing-object",
                "roomName", liveClass.getRoomName(),
                "recordingUrl", "r2://lms/missing.mp4",
                "objectKey", "",
                "metadataObjectKey", "institutes/1/courses/1/batches/1/sessions/1/recordings/metadata.json",
                "storageProvider", "CLOUDFLARE_R2",
                "fileSizeBytes", 0L,
                "durationSeconds", 0L,
                "startedAt", "2026-04-23T12:00:05Z",
                "endedAt", "2026-04-23T13:00:12Z"
        );

        mockMvc.perform(post("/api/v1/internal/jitsi/recordings/finalize")
                        .header(InternalJitsiRequestValidator.API_KEY_HEADER, INTERNAL_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.processingStatus").value("FAILED"));

        LiveClassRecording recording = liveClassRecordingRepository.findByExternalSessionId("jibri-session-missing-object")
                .orElseThrow();
        assertThat(recording.getFailureReason()).isEqualTo("Recording object key is required");
        assertThat(recording.isVisibleToStudents()).isFalse();
    }

    @Test
    void studentCannotAccessRecordingOutsideAssignedBatch() throws Exception {
        LiveClassRecording recording = availableRecording(otherBatchLiveClass, "jibri-session-other-batch");
        String token = loginAndGetToken("student@codevibe.test", "Student@123");

        mockMvc.perform(get("/api/v1/student/recordings/{recordingId}", recording.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void assignedStudentSeesAvailableRecordingInList() throws Exception {
        LiveClassRecording recording = availableRecording(liveClass, "jibri-session-list");
        String token = loginAndGetToken("student@codevibe.test", "Student@123");

        mockMvc.perform(get("/api/v1/student/recordings")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(recording.getId()));
    }

    @Test
    void processingOrFailedRecordingsAreHiddenFromAssignedStudent() throws Exception {
        recordingWithStatus(liveClass, "jibri-session-processing", LiveClassRecordingStatus.PROCESSING);
        LiveClassSession failedLiveClass = liveClass(
                batch,
                course,
                "Failed Recording Hidden",
                LiveClassStatus.COMPLETED,
                LiveClassRecordingStatus.FAILED,
                true);
        recordingWithStatus(failedLiveClass, "jibri-session-failed", LiveClassRecordingStatus.FAILED);
        String token = loginAndGetToken("student@codevibe.test", "Student@123");

        mockMvc.perform(get("/api/v1/student/recordings")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void studentCanGetSignedPlaybackUrlForAssignedRecording() throws Exception {
        LiveClassRecording recording = availableRecording(liveClass, "jibri-session-playback");
        String token = loginAndGetToken("student@codevibe.test", "Student@123");

        mockMvc.perform(get("/api/v1/student/recordings/{recordingId}/playback-url", recording.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.url").value("https://signed.example.com/" + recording.getObjectKey()))
                .andExpect(jsonPath("$.data.canDownload").value(false));
    }

    private Map<String, Object> finalizeBody(LiveClassSession session, String externalSessionId, String objectKey) {
        return Map.of(
                "sessionId", externalSessionId,
                "roomName", session.getRoomName(),
                "recordingUrl", "r2://lms/" + objectKey,
                "objectKey", objectKey,
                "metadataObjectKey", "recordings/%s/metadata.json".formatted(externalSessionId),
                "storageProvider", "CLOUDFLARE_R2",
                "fileSizeBytes", 734003200L,
                "durationSeconds", 3540L,
                "startedAt", "2026-04-23T12:00:05Z",
                "endedAt", "2026-04-23T13:00:12Z"
        );
    }

    private LiveClassRecording availableRecording(LiveClassSession session, String externalSessionId) {
        return recordingWithStatus(session, externalSessionId, LiveClassRecordingStatus.AVAILABLE);
    }

    private LiveClassRecording recordingWithStatus(
            LiveClassSession session,
            String externalSessionId,
            LiveClassRecordingStatus status) {
        LiveClassRecording recording = LiveClassRecording.builder()
                .session(session)
                .liveClassId(session.getId())
                .instituteId(session.getInstitute().getId())
                .courseId(session.getCourse().getId())
                .batchId(session.getBatch().getId())
                .teacherId(session.getHostTeacher().getId())
                .externalSessionId(externalSessionId)
                .roomName(session.getRoomName())
                .storageProvider(StorageProviderType.CLOUDFLARE_R2)
                .bucketName("lms")
                .objectKey(recordingObjectKey(session))
                .metadataObjectKey(metadataObjectKey(session))
                .originalFileName("lecture.mp4")
                .mimeType("video/mp4")
                .sizeBytes(734003200L)
                .durationSeconds(3540L)
                .checksum("etag-recording")
                .recordingStartedAt(Instant.parse("2026-04-23T12:00:05Z"))
                .recordingEndedAt(Instant.parse("2026-04-23T13:00:12Z"))
                .availableAt(status == LiveClassRecordingStatus.AVAILABLE ? Instant.parse("2026-04-23T13:01:00Z") : null)
                .processingStatus(status)
                .visibleToStudents(status == LiveClassRecordingStatus.AVAILABLE)
                .build();
        return liveClassRecordingRepository.save(recording);
    }

    private LiveClassSession liveClass(Batch classBatch, Course classCourse, String title) {
        return liveClass(
                classBatch,
                classCourse,
                title,
                LiveClassStatus.COMPLETED,
                LiveClassRecordingStatus.PROCESSING,
                true);
    }

    private LiveClassSession liveClass(
            Batch classBatch,
            Course classCourse,
            String title,
            LiveClassStatus status,
            LiveClassRecordingStatus recordingStatus,
            boolean autoRecordEnabled) {
        LiveClassSession session = LiveClassSession.builder()
                .institute(institute)
                .course(classCourse)
                .batch(classBatch)
                .hostTeacher(teacher)
                .createdByAdmin(admin)
                .title(title)
                .provider(LiveClassProvider.JITSI)
                .jitsiDomain("meet.lms.codevibestudios.com")
                .roomName("pending-" + title.toLowerCase().replace(' ', '-'))
                .scheduledStartAt(Instant.parse("2026-04-23T12:00:00Z"))
                .scheduledEndAt(Instant.parse("2026-04-23T13:00:00Z"))
                .status(status)
                .recordingStatus(recordingStatus)
                .autoRecordEnabled(autoRecordEnabled)
                .attendanceRequired(true)
                .build();
        session = liveClassSessionRepository.save(session);
        session.setRoomName("liveclass-" + session.getId());
        return liveClassSessionRepository.save(session);
    }

    private String recordingObjectKey(LiveClassSession session) {
        return "institutes/%d/courses/%d/batches/%d/sessions/%d/recordings/lecture.mp4".formatted(
                session.getInstitute().getId(),
                session.getCourse().getId(),
                session.getBatch().getId(),
                session.getId());
    }

    private String finalizedObjectKey(LiveClassSession session, String externalSessionId) {
        return "recordings/%s/liveclass-%d_2026-04-26-17-45-26.mp4".formatted(
                externalSessionId,
                session.getId());
    }

    private String metadataObjectKey(LiveClassSession session) {
        return "institutes/%d/courses/%d/batches/%d/sessions/%d/recordings/metadata.json".formatted(
                session.getInstitute().getId(),
                session.getCourse().getId(),
                session.getBatch().getId(),
                session.getId());
    }

    private StorageObjectMetadata metadataFor(String objectKey) {
        if (objectKey.endsWith("metadata.json")) {
            return new StorageObjectMetadata(
                    "etag-metadata",
                    512L,
                    "application/json",
                    Instant.parse("2026-04-23T13:01:00Z")
            );
        }
        return new StorageObjectMetadata(
                "etag-recording",
                734003200L,
                "video/mp4",
                Instant.parse("2026-04-23T13:01:00Z")
        );
    }

    private Institute institute(String name, String code, String email) {
        return Institute.builder()
                .name(name)
                .code(code)
                .email(email)
                .phone("9999999999")
                .address("Hyderabad")
                .status(Status.ACTIVE)
                .build();
    }

    private Course course(Institute owningInstitute, String title) {
        return Course.builder()
                .institute(owningInstitute)
                .title(title)
                .description(title + " description")
                .category("Science")
                .status(CourseStatus.PUBLISHED)
                .build();
    }

    private Batch batch(Institute owningInstitute, Course owningCourse, String name) {
        return Batch.builder()
                .institute(owningInstitute)
                .course(owningCourse)
                .name(name)
                .startDate(LocalDate.parse("2026-04-01"))
                .endDate(LocalDate.parse("2026-06-30"))
                .status(Status.ACTIVE)
                .build();
    }

    private User user(
            Institute owningInstitute,
            String firstName,
            String lastName,
            String email,
            RoleType role,
            String rawPassword) {
        return User.builder()
                .institute(owningInstitute)
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .phone("9000000000")
                .password(passwordEncoder.encode(rawPassword))
                .role(role)
                .status(Status.ACTIVE)
                .build();
    }

    private BatchStudent batchStudent(Batch owningBatch, User student) {
        BatchStudent batchStudent = new BatchStudent();
        batchStudent.setBatch(owningBatch);
        batchStudent.setStudent(student);
        return batchStudent;
    }

    private BatchTeacher batchTeacher(Batch owningBatch, User teacher) {
        BatchTeacher batchTeacher = new BatchTeacher();
        batchTeacher.setBatch(owningBatch);
        batchTeacher.setTeacher(teacher);
        return batchTeacher;
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode root = objectMapper.readTree(response);
        return root.path("data").path("accessToken").asText();
    }
}
