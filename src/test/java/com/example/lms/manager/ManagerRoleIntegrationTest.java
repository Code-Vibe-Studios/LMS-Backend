package com.example.lms.manager;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.repository.BatchRepository;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.academic.course.repository.CourseRepository;
import com.example.lms.common.enums.CourseStatus;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.enums.Status;
import com.example.lms.institute.entity.Institute;
import com.example.lms.institute.repository.InstituteRepository;
import com.example.lms.user.entity.User;
import com.example.lms.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ManagerRoleIntegrationTest {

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
    private PasswordEncoder passwordEncoder;

    private Institute institute;
    private Institute otherInstitute;
    private User instituteAdmin;
    private User otherInstituteAdmin;

    @BeforeEach
    void setUp() {
        institute = instituteRepository.save(Institute.builder()
                .name("ABC Institute")
                .code("ABC001")
                .email("contact@abc.com")
                .phone("9876543210")
                .address("Hyderabad")
                .status(Status.ACTIVE)
                .build());

        otherInstitute = instituteRepository.save(Institute.builder()
                .name("XYZ Institute")
                .code("XYZ001")
                .email("contact@xyz.com")
                .phone("9999999998")
                .address("Bengaluru")
                .status(Status.ACTIVE)
                .build());

        instituteAdmin = userRepository.save(user(
                institute,
                "Admin",
                "One",
                "admin@abc.com",
                RoleType.INSTITUTE_ADMIN,
                "Admin@123",
                Status.ACTIVE
        ));
        otherInstituteAdmin = userRepository.save(user(
                otherInstitute,
                "Admin",
                "Two",
                "admin@xyz.com",
                RoleType.INSTITUTE_ADMIN,
                "Admin@123",
                Status.ACTIVE
        ));
    }

    @Test
    void instituteAdminCanCreateManagerAndManagerCanRunInstituteOperations() throws Exception {
        String adminToken = loginAndGetToken("admin@abc.com", "Admin@123");

        JsonNode managerNode = createManager(adminToken, "manager@abc.com", "Manager@123");
        Long managerId = managerNode.path("id").asLong();

        String managerToken = loginAndGetToken("manager@abc.com", "Manager@123");

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("MANAGER"))
                .andExpect(jsonPath("$.data.id").value(managerId));

        Long teacherId = createTeacher(managerToken, "teacher.manager@abc.com", "Teacher@123");
        Long studentId = createStudent(managerToken, "student.manager@abc.com", "Student@123");
        Long courseId = createCourse(managerToken, "Manager Operated Course");
        Long batchId = createBatch(managerToken, courseId, "Manager Batch A");

        mockMvc.perform(post("/api/v1/institute-admin/batches/{batchId}/teachers", batchId)
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("teacherIds", List.of(teacherId)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.addedCount").value(1));

        mockMvc.perform(post("/api/v1/institute-admin/batches/{batchId}/students", batchId)
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("studentIds", List.of(studentId)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.addedCount").value(1));

        mockMvc.perform(get("/api/v1/institute-admin/teachers")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", hasItem(teacherId.intValue())));

        mockMvc.perform(get("/api/v1/institute-admin/students")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", hasItem(studentId.intValue())));

        mockMvc.perform(get("/api/v1/institute-admin/dashboard")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void managerCannotCreateManagerOrInstituteAdminAndCannotChangeAdminManagerStatus() throws Exception {
        String adminToken = loginAndGetToken("admin@abc.com", "Admin@123");
        JsonNode managerNode = createManager(adminToken, "manager.restricted@abc.com", "Manager@123");
        Long managerId = managerNode.path("id").asLong();
        String managerToken = loginAndGetToken("manager.restricted@abc.com", "Manager@123");

        mockMvc.perform(post("/api/v1/institute-admin/managers")
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "firstName", "Nested",
                                "lastName", "Manager",
                                "email", "nested.manager@abc.com",
                                "phone", "9999999010",
                                "password", "Manager@123",
                                "status", "ACTIVE"
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));

        mockMvc.perform(post("/api/v1/super-admin/institute-admins")
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "firstName", "Escalated",
                                "lastName", "Admin",
                                "email", "escalated.admin@abc.com",
                                "phone", "9999999009",
                                "password", "Admin@123",
                                "instituteId", institute.getId(),
                                "status", "ACTIVE"
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));

        mockMvc.perform(patch("/api/v1/institute-admin/teachers/{id}/status", instituteAdmin.getId())
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "INACTIVE"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found"));

        mockMvc.perform(patch("/api/v1/institute-admin/teachers/{id}/status", managerId)
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "INACTIVE"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found"));
    }

    @Test
    void managerCannotAccessAnotherInstituteDataAndSuperAdminBehaviorRemainsUnchanged() throws Exception {
        String ownAdminToken = loginAndGetToken("admin@abc.com", "Admin@123");
        JsonNode managerNode = createManager(ownAdminToken, "manager.scope@abc.com", "Manager@123");
        String managerToken = loginAndGetToken("manager.scope@abc.com", "Manager@123");

        User crossInstituteTeacher = userRepository.save(user(
                otherInstitute,
                "Teacher",
                "External",
                "external.teacher@xyz.com",
                RoleType.TEACHER,
                "Teacher@123",
                Status.ACTIVE
        ));

        Long ownCourseId = createCourse(managerToken, "Tenant Scoped Course");
        Long ownBatchId = createBatch(managerToken, ownCourseId, "Tenant Scoped Batch");

        mockMvc.perform(post("/api/v1/institute-admin/batches/{batchId}/teachers", ownBatchId)
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("teacherIds", List.of(crossInstituteTeacher.getId())))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Teacher does not belong to your institute for ids: " + crossInstituteTeacher.getId()));

        Course otherCourse = courseRepository.save(Course.builder()
                .institute(otherInstitute)
                .title("Other Institute Course")
                .description("Cross-tenant course")
                .category("Programming")
                .thumbnailUrl("https://cdn.example.com/other.png")
                .status(CourseStatus.PUBLISHED)
                .build());
        Batch otherBatch = batchRepository.save(Batch.builder()
                .institute(otherInstitute)
                .course(otherCourse)
                .name("Other Institute Batch")
                .startDate(LocalDate.of(2026, 4, 1))
                .endDate(LocalDate.of(2026, 6, 1))
                .status(Status.ACTIVE)
                .build());

        mockMvc.perform(get("/api/v1/institute-admin/batches/{batchId}/teachers", otherBatch.getId())
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Batch does not belong to your institute"));

        String superAdminToken = loginAndGetToken("codevibestudios@gmail.com", "password");
        mockMvc.perform(get("/api/v1/super-admin/dashboard")
                        .header("Authorization", "Bearer " + superAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    private JsonNode createManager(String adminToken, String email, String password) throws Exception {
        String response = mockMvc.perform(post("/api/v1/institute-admin/managers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "firstName", "Maya",
                                "lastName", "Manager",
                                "email", email,
                                "phone", "9999999001",
                                "password", password,
                                "status", "ACTIVE"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.role").value("MANAGER"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response).path("data");
    }

    private Long createTeacher(String token, String email, String password) throws Exception {
        String response = mockMvc.perform(post("/api/v1/institute-admin/teachers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "firstName", "Teacher",
                                "lastName", "Manager",
                                "email", email,
                                "phone", "9999999002",
                                "password", password,
                                "status", "ACTIVE"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.role").value("TEACHER"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private Long createStudent(String token, String email, String password) throws Exception {
        String response = mockMvc.perform(post("/api/v1/institute-admin/students")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "firstName", "Student",
                                "lastName", "Manager",
                                "email", email,
                                "phone", "9999999003",
                                "password", password,
                                "status", "ACTIVE"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.role").value("STUDENT"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private Long createCourse(String token, String title) throws Exception {
        String response = mockMvc.perform(post("/api/v1/institute-admin/courses")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", title,
                                "description", "Course created by manager",
                                "category", "Programming",
                                "thumbnailUrl", "https://cdn.example.com/manager-course.png",
                                "status", "PUBLISHED"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private Long createBatch(String token, Long courseId, String name) throws Exception {
        String response = mockMvc.perform(post("/api/v1/institute-admin/batches")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "courseId", courseId,
                                "name", name,
                                "startDate", "2026-05-01",
                                "endDate", "2026-08-01",
                                "status", "ACTIVE"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private User user(
            Institute institute,
            String firstName,
            String lastName,
            String email,
            RoleType role,
            String password,
            Status status) {
        return User.builder()
                .institute(institute)
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .phone("9999999999")
                .password(passwordEncoder.encode(password))
                .role(role)
                .status(status)
                .build();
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
