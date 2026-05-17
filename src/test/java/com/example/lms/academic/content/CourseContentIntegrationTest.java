package com.example.lms.academic.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.entity.BatchStudent;
import com.example.lms.academic.batch.entity.BatchTeacher;
import com.example.lms.academic.batch.repository.BatchRepository;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.batch.repository.BatchTeacherRepository;
import com.example.lms.academic.content.entity.CourseContent;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import com.example.lms.academic.content.repository.CourseContentRepository;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.academic.course.repository.CourseRepository;
import com.example.lms.common.enums.CourseStatus;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.enums.Status;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.institute.entity.Institute;
import com.example.lms.institute.repository.InstituteRepository;
import com.example.lms.storage.dto.PresignedDownloadUrlResponse;
import com.example.lms.storage.dto.PresignedUploadUrlResponse;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CourseContentIntegrationTest {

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
    private BatchTeacherRepository batchTeacherRepository;

    @Autowired
    private BatchStudentRepository batchStudentRepository;

    @Autowired
    private CourseContentRepository courseContentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private StorageService storageService;

    private Institute institute;
    private Institute otherInstitute;
    private User teacher;
    private User coTeacher;
    private User student;
    private User otherBatchStudent;
    private User externalTeacher;
    private Batch batch;
    private Batch otherBatch;
    private Batch externalBatch;
    private Course course;
    private Course otherCourse;
    private Course externalCourse;

    @BeforeEach
    void setUp() {
        institute = instituteRepository.save(institute("ABC Institute", "ABC001", "contact@abc.com"));
        otherInstitute = instituteRepository.save(institute("XYZ Institute", "XYZ001", "contact@xyz.com"));

        teacher = userRepository.save(user(institute, "Teacher", "One", "teacher1@abc.com", RoleType.TEACHER, "Teacher@123"));
        coTeacher = userRepository.save(user(institute, "Teacher", "Two", "teacher2@abc.com", RoleType.TEACHER, "Teacher@123"));
        student = userRepository.save(user(institute, "Student", "One", "student1@abc.com", RoleType.STUDENT, "Student@123"));
        otherBatchStudent = userRepository.save(user(institute, "Student", "Two", "student2@abc.com", RoleType.STUDENT, "Student@123"));
        externalTeacher = userRepository.save(user(otherInstitute, "Teacher", "Three", "teacher3@xyz.com", RoleType.TEACHER, "Teacher@123"));

        course = courseRepository.save(course(institute, "Spring Boot Masterclass"));
        otherCourse = courseRepository.save(course(institute, "Kafka Fundamentals"));
        externalCourse = courseRepository.save(course(otherInstitute, "External Course"));

        batch = batchRepository.save(batch(institute, course, "Spring Boot April"));
        otherBatch = batchRepository.save(batch(institute, otherCourse, "Kafka April"));
        externalBatch = batchRepository.save(batch(otherInstitute, externalCourse, "External Batch"));

        batchTeacherRepository.save(batchTeacher(batch, teacher));
        batchTeacherRepository.save(batchTeacher(batch, coTeacher));
        batchTeacherRepository.save(batchTeacher(externalBatch, externalTeacher));

        batchStudentRepository.save(batchStudent(batch, student));
        batchStudentRepository.save(batchStudent(otherBatch, otherBatchStudent));

        when(storageService.getBucketName()).thenReturn("lms");
        when(storageService.buildPublicUrl(anyString()))
                .thenAnswer(invocation -> "https://cdn.example.com/" + invocation.getArgument(0, String.class));
        when(storageService.buildObjectKey(anyLong(), anyLong(), anyLong(), anyLong(), anyString()))
                .thenAnswer(invocation -> "institutes/%d/courses/%d/batches/%d/content/%d/%s".formatted(
                        invocation.getArgument(0, Long.class),
                        invocation.getArgument(1, Long.class),
                        invocation.getArgument(2, Long.class),
                        invocation.getArgument(3, Long.class),
                        sanitizeFileName(invocation.getArgument(4, String.class))
                ));
        when(storageService.generatePresignedUploadUrl(anyString(), anyString()))
                .thenAnswer(invocation -> new PresignedUploadUrlResponse(
                        "https://upload.example.com/" + invocation.getArgument(0, String.class),
                        "PUT",
                        Map.of("Content-Type", invocation.getArgument(1, String.class)),
                        900,
                        Instant.parse("2026-04-04T10:15:30Z")
                ));
        when(storageService.generatePresignedDownloadUrl(anyString(), anyString()))
                .thenAnswer(invocation -> new PresignedDownloadUrlResponse(
                        "https://download.example.com/" + invocation.getArgument(0, String.class),
                        "GET",
                        Map.of(),
                        300,
                        Instant.parse("2026-04-04T10:20:30Z")
                ));
        when(storageService.headObject(anyString()))
                .thenAnswer(invocation -> buildMetadata(invocation.getArgument(0, String.class)));
    }

    @Test
    void teacherShouldSeeCompletedUploadImmediatelyInTeacherList() throws Exception {
        String teacherToken = loginAndGetToken("teacher1@abc.com", "Teacher@123");
        long contentId = initializeUpload(
                teacherToken,
                batch,
                course,
                "Week 1 Session",
                "week-1.pdf",
                "application/pdf",
                2048L,
                CourseContentStatus.PUBLISHED
        );

        completeUpload(teacherToken, contentId);

        mockMvc.perform(get("/api/v1/teacher/content")
                        .header("Authorization", "Bearer " + teacherToken)
                        .param("batchId", batch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(contentId))
                .andExpect(jsonPath("$.data.content[0].uploadCompleted").value(true))
                .andExpect(jsonPath("$.data.content[0].status").value("PUBLISHED"));
    }

    @Test
    void draftContentShouldBeVisibleToTeacherButHiddenFromStudent() throws Exception {
        String teacherToken = loginAndGetToken("teacher1@abc.com", "Teacher@123");
        long contentId = initializeUpload(
                teacherToken,
                batch,
                course,
                "Draft Notes",
                "draft-notes.pdf",
                "application/pdf",
                2048L,
                CourseContentStatus.DRAFT
        );

        completeUpload(teacherToken, contentId);

        mockMvc.perform(get("/api/v1/teacher/content")
                        .header("Authorization", "Bearer " + teacherToken)
                        .param("batchId", batch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(contentId))
                .andExpect(jsonPath("$.data.content[0].status").value("DRAFT"));

        String studentToken = loginAndGetToken("student1@abc.com", "Student@123");
        mockMvc.perform(get("/api/v1/student/content")
                        .header("Authorization", "Bearer " + studentToken)
                        .param("batchId", batch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(0));
    }

    @Test
    void publishedContentShouldBeVisibleToAssignedStudentOnlyAfterCompletion() throws Exception {
        String teacherToken = loginAndGetToken("teacher1@abc.com", "Teacher@123");
        long contentId = initializeUpload(
                teacherToken,
                batch,
                course,
                "Published Recording",
                "published.mp4",
                "video/mp4",
                104857600L,
                CourseContentStatus.PUBLISHED
        );

        completeUpload(teacherToken, contentId);

        String studentToken = loginAndGetToken("student1@abc.com", "Student@123");
        mockMvc.perform(get("/api/v1/student/content")
                        .header("Authorization", "Bearer " + studentToken)
                        .param("batchId", batch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(contentId))
                .andExpect(jsonPath("$.data.content[0].status").value("PUBLISHED"));

        mockMvc.perform(get("/api/v1/student/content/{id}", contentId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(contentId))
                .andExpect(jsonPath("$.data.uploadCompleted").value(true));
    }

    @Test
    void studentFromAnotherBatchShouldNotSeePublishedContent() throws Exception {
        String teacherToken = loginAndGetToken("teacher1@abc.com", "Teacher@123");
        long contentId = initializeUpload(
                teacherToken,
                batch,
                course,
                "Restricted Content",
                "restricted.pdf",
                "application/pdf",
                2048L,
                CourseContentStatus.PUBLISHED
        );

        completeUpload(teacherToken, contentId);

        String studentToken = loginAndGetToken("student2@abc.com", "Student@123");
        mockMvc.perform(get("/api/v1/student/content")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(0));

        mockMvc.perform(get("/api/v1/student/content/{id}", contentId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Student is not assigned to the requested batch"));
    }

    @Test
    void teacherFromAnotherInstituteShouldNotSeeContent() throws Exception {
        String teacherToken = loginAndGetToken("teacher1@abc.com", "Teacher@123");
        long contentId = initializeUpload(
                teacherToken,
                batch,
                course,
                "Institute Private Content",
                "private.pdf",
                "application/pdf",
                2048L,
                CourseContentStatus.PUBLISHED
        );

        completeUpload(teacherToken, contentId);

        String externalTeacherToken = loginAndGetToken("teacher3@xyz.com", "Teacher@123");
        mockMvc.perform(get("/api/v1/teacher/content")
                        .header("Authorization", "Bearer " + externalTeacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(0));

        mockMvc.perform(get("/api/v1/teacher/content/{id}", contentId)
                        .header("Authorization", "Bearer " + externalTeacherToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You do not have access to this institute's content"));
    }

    @Test
    void archivedAndSoftDeletedContentShouldBeHiddenAppropriately() throws Exception {
        CourseContent archivedContent = completedContent(batch, course, teacher, "Archived Content", CourseContentStatus.ARCHIVED, false);
        CourseContent deletedContent = completedContent(batch, course, teacher, "Deleted Content", CourseContentStatus.PUBLISHED, true);

        String teacherToken = loginAndGetToken("teacher1@abc.com", "Teacher@123");
        mockMvc.perform(get("/api/v1/teacher/content")
                        .header("Authorization", "Bearer " + teacherToken)
                        .param("batchId", batch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(archivedContent.getId()))
                .andExpect(jsonPath("$.data.content[0].status").value("ARCHIVED"));

        String studentToken = loginAndGetToken("student1@abc.com", "Student@123");
        mockMvc.perform(get("/api/v1/student/content")
                        .header("Authorization", "Bearer " + studentToken)
                        .param("batchId", batch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(0));

        assertThat(courseContentRepository.findById(deletedContent.getId())).isPresent();
    }

    @Test
    void incompleteUploadShouldBeHiddenFromTeacherAndStudentLists() throws Exception {
        String teacherToken = loginAndGetToken("teacher1@abc.com", "Teacher@123");
        long contentId = initializeUpload(
                teacherToken,
                batch,
                course,
                "Incomplete Upload",
                "incomplete.pdf",
                "application/pdf",
                2048L,
                CourseContentStatus.PUBLISHED
        );

        mockMvc.perform(get("/api/v1/teacher/content")
                        .header("Authorization", "Bearer " + teacherToken)
                        .param("batchId", batch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(0));

        String studentToken = loginAndGetToken("student1@abc.com", "Student@123");
        mockMvc.perform(get("/api/v1/student/content")
                        .header("Authorization", "Bearer " + studentToken)
                        .param("batchId", batch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(0));

        CourseContent storedContent = courseContentRepository.findById(contentId).orElseThrow();
        assertThat(storedContent.isUploadCompleted()).isFalse();
    }

    @Test
    void completeUploadFailureShouldNotLeaveVisibleBrokenRecord() throws Exception {
        String teacherToken = loginAndGetToken("teacher1@abc.com", "Teacher@123");
        long contentId = initializeUpload(
                teacherToken,
                batch,
                course,
                "Broken Upload",
                "broken.pdf",
                "application/pdf",
                2048L,
                CourseContentStatus.PUBLISHED
        );

        when(storageService.headObject(anyString()))
                .thenThrow(new ResourceNotFoundException("Uploaded object was not found in storage"));

        mockMvc.perform(post("/api/v1/teacher/content/{id}/complete-upload", contentId)
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "durationSeconds", 60,
                                "thumbnailUrl", "https://cdn.example.com/thumb-broken.jpg"
                        ))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Uploaded object was not found in storage"));

        mockMvc.perform(get("/api/v1/teacher/content")
                        .header("Authorization", "Bearer " + teacherToken)
                        .param("batchId", batch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(0));

        String studentToken = loginAndGetToken("student1@abc.com", "Student@123");
        mockMvc.perform(get("/api/v1/student/content")
                        .header("Authorization", "Bearer " + studentToken)
                        .param("batchId", batch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(0));

        CourseContent storedContent = courseContentRepository.findById(contentId).orElseThrow();
        assertThat(storedContent.isUploadCompleted()).isFalse();
    }

    @Test
    void teacherAssignedToSameBatchShouldSeeAnotherTeachersUpload() throws Exception {
        String teacherToken = loginAndGetToken("teacher1@abc.com", "Teacher@123");
        long contentId = initializeUpload(
                teacherToken,
                batch,
                course,
                "Shared Batch Content",
                "shared.pdf",
                "application/pdf",
                2048L,
                CourseContentStatus.PUBLISHED
        );

        completeUpload(teacherToken, contentId);

        String coTeacherToken = loginAndGetToken("teacher2@abc.com", "Teacher@123");
        mockMvc.perform(get("/api/v1/teacher/content")
                        .header("Authorization", "Bearer " + coTeacherToken)
                        .param("batchId", batch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(contentId))
                .andExpect(jsonPath("$.data.content[0].uploadedByUserId").value(teacher.getId()));
    }

    @Test
    void uploadInitShouldSupportFrontendAliasesAndDefaults() throws Exception {
        String teacherToken = loginAndGetToken("teacher1@abc.com", "Teacher@123");

        String uploadInitResponse = mockMvc.perform(post("/api/v1/teacher/content/upload-init")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "batchId", batch.getId(),
                                "courseId", course.getId(),
                                "title", "Frontend Payload",
                                "description", "Uses fileName/fileType/size",
                                "contentType", "VIDEO",
                                "fileName", "frontend.mp4",
                                "fileType", "video/mp4",
                                "size", 2048L
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.objectKey", containsString("/frontend.mp4")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        long contentId = objectMapper.readTree(uploadInitResponse).path("data").path("contentId").asLong();
        CourseContent savedContent = courseContentRepository.findById(contentId).orElseThrow();

        assertThat(savedContent.getOriginalFileName()).isEqualTo("frontend.mp4");
        assertThat(savedContent.getContentTypeMime()).isEqualTo("video/mp4");
        assertThat(savedContent.getFileSize()).isEqualTo(2048L);
        assertThat(savedContent.getOrderIndex()).isEqualTo(0);
        assertThat(savedContent.getStatus()).isEqualTo(CourseContentStatus.DRAFT);
        assertThat(savedContent.isUploadCompleted()).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
            "image/png, whiteboard.png, IMAGE, 2097152",
            "image/jpeg, cover.jpg, IMAGE, 3145728",
            "video/mp4, lesson.mp4, VIDEO, 10485760",
            "video/x-matroska, lesson.mkv, VIDEO, 10485760",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document, notes.docx, DOCUMENT, 1048576",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation, slides.pptx, DOCUMENT, 1048576"
    })
    void uploadInitShouldAcceptExpandedSupportedMimeTypes(
            String mimeType,
            String originalFileName,
            CourseContentType expectedContentType,
            long fileSize) throws Exception {
        String teacherToken = loginAndGetToken("teacher1@abc.com", "Teacher@123");

        String response = mockMvc.perform(post("/api/v1/teacher/content/upload-init")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "batchId", batch.getId(),
                                "courseId", course.getId(),
                                "title", "Supported " + originalFileName,
                                "description", "Expanded MIME support",
                                "originalFileName", originalFileName,
                                "mimeType", mimeType,
                                "fileSize", fileSize
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.objectKey", containsString("/")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        long contentId = objectMapper.readTree(response).path("data").path("contentId").asLong();
        CourseContent savedContent = courseContentRepository.findById(contentId).orElseThrow();

        assertThat(savedContent.getOriginalFileName()).isEqualTo(originalFileName);
        assertThat(savedContent.getContentTypeMime()).isEqualTo(mimeType);
        assertThat(savedContent.getContentType()).isEqualTo(expectedContentType);
        assertThat(savedContent.getFileSize()).isEqualTo(fileSize);
        assertThat(savedContent.getStatus()).isEqualTo(CourseContentStatus.DRAFT);
        assertThat(savedContent.isUploadCompleted()).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
            "application/x-msdownload, malware.exe",
            "text/javascript, bootstrap.js"
    })
    void uploadInitShouldRejectUnsupportedMimeTypes(String mimeType, String originalFileName) throws Exception {
        String teacherToken = loginAndGetToken("teacher1@abc.com", "Teacher@123");

        mockMvc.perform(post("/api/v1/teacher/content/upload-init")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "batchId", batch.getId(),
                                "courseId", course.getId(),
                                "title", "Unsupported " + originalFileName,
                                "description", "Should fail MIME validation",
                                "originalFileName", originalFileName,
                                "mimeType", mimeType,
                                "fileSize", 1024L
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unsupported file type: " + mimeType));
    }

    @Test
    void publishEndpointShouldExposeDraftToStudentOnlyAfterPublishing() throws Exception {
        String teacherToken = loginAndGetToken("teacher1@abc.com", "Teacher@123");
        long contentId = initializeUpload(
                teacherToken,
                batch,
                course,
                "Publish Later",
                "publish-later.pdf",
                "application/pdf",
                2048L,
                CourseContentStatus.DRAFT
        );
        completeUpload(teacherToken, contentId);

        String studentToken = loginAndGetToken("student1@abc.com", "Student@123");
        mockMvc.perform(get("/api/v1/student/content")
                        .header("Authorization", "Bearer " + studentToken)
                        .param("batchId", batch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(0));

        mockMvc.perform(patch("/api/v1/teacher/content/{id}/publish", contentId)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));

        mockMvc.perform(get("/api/v1/student/content")
                        .header("Authorization", "Bearer " + studentToken)
                        .param("batchId", batch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(contentId));
    }

    private Institute institute(String name, String code, String email) {
        return Institute.builder()
                .name(name)
                .code(code)
                .email(email)
                .phone("9876543210")
                .address("Hyderabad")
                .status(Status.ACTIVE)
                .build();
    }

    private Course course(Institute institute, String title) {
        return Course.builder()
                .institute(institute)
                .title(title)
                .description(title + " description")
                .category("Programming")
                .thumbnailUrl("https://cdn.example.com/" + sanitizeFileName(title) + ".png")
                .status(CourseStatus.PUBLISHED)
                .build();
    }

    private Batch batch(Institute institute, Course course, String name) {
        return Batch.builder()
                .institute(institute)
                .course(course)
                .name(name)
                .startDate(LocalDate.of(2026, 4, 10))
                .endDate(LocalDate.of(2026, 6, 10))
                .status(Status.ACTIVE)
                .build();
    }

    private User user(
            Institute institute,
            String firstName,
            String lastName,
            String email,
            RoleType role,
            String password) {
        return User.builder()
                .institute(institute)
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .phone("9999999999")
                .password(passwordEncoder.encode(password))
                .role(role)
                .status(Status.ACTIVE)
                .build();
    }

    private BatchTeacher batchTeacher(Batch targetBatch, User user) {
        BatchTeacher batchTeacher = new BatchTeacher();
        batchTeacher.setBatch(targetBatch);
        batchTeacher.setTeacher(user);
        return batchTeacher;
    }

    private BatchStudent batchStudent(Batch targetBatch, User user) {
        BatchStudent batchStudent = new BatchStudent();
        batchStudent.setBatch(targetBatch);
        batchStudent.setStudent(user);
        return batchStudent;
    }

    private long initializeUpload(
            String teacherToken,
            Batch targetBatch,
            Course targetCourse,
            String title,
            String originalFileName,
            String mimeType,
            long fileSize,
            CourseContentStatus statusValue) throws Exception {
        String response = mockMvc.perform(post("/api/v1/teacher/content/upload-init")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "batchId", targetBatch.getId(),
                                "courseId", targetCourse.getId(),
                                "title", title,
                                "description", title + " description",
                                "originalFileName", originalFileName,
                                "mimeType", mimeType,
                                "fileSize", fileSize,
                                "orderIndex", 1,
                                "status", statusValue.name()
                        ))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response).path("data").path("contentId").asLong();
    }

    private void completeUpload(String teacherToken, long contentId) throws Exception {
        mockMvc.perform(post("/api/v1/teacher/content/{id}/complete-upload", contentId)
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "durationSeconds", 1800,
                                "thumbnailUrl", "https://cdn.example.com/thumb-" + contentId + ".jpg"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(contentId))
                .andExpect(jsonPath("$.data.uploadCompleted").value(true));
    }

    private CourseContent completedContent(
            Batch targetBatch,
            Course targetCourse,
            User uploader,
            String title,
            CourseContentStatus statusValue,
            boolean deleted) {
        return courseContentRepository.save(CourseContent.builder()
                .institute(targetBatch.getInstitute())
                .course(targetCourse)
                .batch(targetBatch)
                .title(title)
                .description(title + " description")
                .contentType(CourseContentType.DOCUMENT)
                .fileName(sanitizeFileName(title) + ".pdf")
                .originalFileName(sanitizeFileName(title) + ".pdf")
                .contentTypeMime("application/pdf")
                .fileSize(1024L)
                .storageProvider(StorageProviderType.R2)
                .storageBucket("lms")
                .objectKey("institutes/%d/courses/%d/batches/%d/content/%d/%s.pdf".formatted(
                        targetBatch.getInstitute().getId(),
                        targetCourse.getId(),
                        targetBatch.getId(),
                        System.nanoTime(),
                        sanitizeFileName(title)))
                .orderIndex(1)
                .status(statusValue)
                .uploadCompleted(true)
                .uploadedByUser(uploader)
                .deleted(deleted)
                .build());
    }

    private StorageObjectMetadata buildMetadata(String objectKey) {
        if (objectKey.endsWith(".mp4")) {
            return new StorageObjectMetadata(
                    "etag-video",
                    104857600L,
                    "video/mp4",
                    Instant.parse("2026-04-04T10:15:30Z")
            );
        }
        if (objectKey.endsWith(".mkv")) {
            return new StorageObjectMetadata(
                    "etag-video-mkv",
                    104857600L,
                    "video/x-matroska",
                    Instant.parse("2026-04-04T10:15:30Z")
            );
        }
        if (objectKey.endsWith(".png")) {
            return new StorageObjectMetadata(
                    "etag-image-png",
                    2097152L,
                    "image/png",
                    Instant.parse("2026-04-04T10:15:30Z")
            );
        }
        if (objectKey.endsWith(".jpg") || objectKey.endsWith(".jpeg")) {
            return new StorageObjectMetadata(
                    "etag-image-jpeg",
                    3145728L,
                    "image/jpeg",
                    Instant.parse("2026-04-04T10:15:30Z")
            );
        }
        if (objectKey.endsWith(".docx")) {
            return new StorageObjectMetadata(
                    "etag-docx",
                    1048576L,
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    Instant.parse("2026-04-04T10:15:30Z")
            );
        }
        if (objectKey.endsWith(".pptx")) {
            return new StorageObjectMetadata(
                    "etag-pptx",
                    1048576L,
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                    Instant.parse("2026-04-04T10:15:30Z")
            );
        }
        return new StorageObjectMetadata(
                "etag-pdf",
                2048L,
                "application/pdf",
                Instant.parse("2026-04-04T10:15:30Z")
        );
    }

    private String sanitizeFileName(String value) {
        return value.replace(' ', '-').replace('/', '-').replace('\\', '-');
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
