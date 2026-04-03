package com.example.lms.academic.batch;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.entity.BatchStudent;
import com.example.lms.academic.batch.entity.BatchTeacher;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.batch.repository.BatchTeacherRepository;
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
class InstituteAdminBatchMembershipIntegrationTest {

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
    private com.example.lms.academic.batch.repository.BatchRepository batchRepository;

    @Autowired
    private BatchTeacherRepository batchTeacherRepository;

    @Autowired
    private BatchStudentRepository batchStudentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Institute institute;
    private Institute otherInstitute;
    private User instituteAdmin;
    private User teacherUser;
    private User teacherTwo;
    private User crossInstituteTeacher;
    private User studentOne;
    private User studentTwo;
    private Batch batch;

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
                "User",
                "admin@abc.com",
                RoleType.INSTITUTE_ADMIN,
                Status.ACTIVE,
                "Admin@123"
        ));
        teacherUser = userRepository.save(user(
                institute,
                "Teacher",
                "One",
                "teacher1@abc.com",
                RoleType.TEACHER,
                Status.ACTIVE,
                "Teacher@123"
        ));
        teacherTwo = userRepository.save(user(
                institute,
                "Teacher",
                "Two",
                "teacher2@abc.com",
                RoleType.TEACHER,
                Status.ACTIVE,
                "Teacher@123"
        ));
        crossInstituteTeacher = userRepository.save(user(
                otherInstitute,
                "Teacher",
                "Elsewhere",
                "teacher@xyz.com",
                RoleType.TEACHER,
                Status.ACTIVE,
                "Teacher@123"
        ));
        studentOne = userRepository.save(user(
                institute,
                "Student",
                "One",
                "student1@abc.com",
                RoleType.STUDENT,
                Status.ACTIVE,
                "Student@123"
        ));
        studentTwo = userRepository.save(user(
                institute,
                "Student",
                "Two",
                "student2@abc.com",
                RoleType.STUDENT,
                Status.ACTIVE,
                "Student@123"
        ));

        Course course = courseRepository.save(Course.builder()
                .institute(institute)
                .title("Spring Boot Masterclass")
                .description("Backend course")
                .category("Programming")
                .thumbnailUrl("https://cdn.example.com/spring.png")
                .status(CourseStatus.PUBLISHED)
                .build());

        batch = batchRepository.save(Batch.builder()
                .institute(institute)
                .course(course)
                .name("Spring Boot April")
                .startDate(LocalDate.of(2026, 4, 10))
                .endDate(LocalDate.of(2026, 6, 10))
                .status(Status.ACTIVE)
                .build());
    }

    @Test
    void instituteAdminShouldAppendAndListTeachersAndStudentsForExistingBatch() throws Exception {
        batchTeacherRepository.save(batchTeacher(batch, teacherUser));
        batchStudentRepository.save(batchStudent(batch, studentOne));

        String token = loginAndGetToken("admin@abc.com", "Admin@123");

        mockMvc.perform(post("/api/v1/institute-admin/batches/{batchId}/teachers", batch.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "teacherIds", new Long[]{teacherUser.getId(), teacherTwo.getId()}
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.addedCount").value(1))
                .andExpect(jsonPath("$.data.skippedCount").value(1))
                .andExpect(jsonPath("$.data.addedIds[0]").value(teacherTwo.getId()))
                .andExpect(jsonPath("$.data.skippedIds[0]").value(teacherUser.getId()));

        mockMvc.perform(get("/api/v1/institute-admin/batches/{batchId}/teachers", batch.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[*].teacherId", hasItem(teacherUser.getId().intValue())))
                .andExpect(jsonPath("$.data[*].teacherId", hasItem(teacherTwo.getId().intValue())));

        mockMvc.perform(post("/api/v1/institute-admin/batches/{batchId}/students", batch.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentIds", new Long[]{studentOne.getId(), studentTwo.getId()}
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.addedCount").value(1))
                .andExpect(jsonPath("$.data.skippedCount").value(1))
                .andExpect(jsonPath("$.data.addedIds[0]").value(studentTwo.getId()))
                .andExpect(jsonPath("$.data.skippedIds[0]").value(studentOne.getId()));

        mockMvc.perform(get("/api/v1/institute-admin/batches/{batchId}/students", batch.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[*].studentId", hasItem(studentOne.getId().intValue())))
                .andExpect(jsonPath("$.data[*].studentId", hasItem(studentTwo.getId().intValue())));
    }

    @Test
    void instituteAdminShouldRemoveTeacherAndStudentFromBatch() throws Exception {
        batchTeacherRepository.save(batchTeacher(batch, teacherUser));
        batchStudentRepository.save(batchStudent(batch, studentOne));

        String token = loginAndGetToken("admin@abc.com", "Admin@123");

        mockMvc.perform(delete("/api/v1/institute-admin/batches/{batchId}/teachers/{teacherId}", batch.getId(), teacherUser.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.removedCount").value(1))
                .andExpect(jsonPath("$.data.removedIds[0]").value(teacherUser.getId()));

        mockMvc.perform(delete("/api/v1/institute-admin/batches/{batchId}/students/{studentId}", batch.getId(), studentOne.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.removedCount").value(1))
                .andExpect(jsonPath("$.data.removedIds[0]").value(studentOne.getId()));

        mockMvc.perform(get("/api/v1/institute-admin/batches/{batchId}/teachers", batch.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(get("/api/v1/institute-admin/batches/{batchId}/students", batch.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void instituteAdminShouldRejectCrossInstituteAndWrongRoleAssignments() throws Exception {
        String token = loginAndGetToken("admin@abc.com", "Admin@123");

        mockMvc.perform(post("/api/v1/institute-admin/batches/{batchId}/teachers", batch.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "teacherIds", new Long[]{crossInstituteTeacher.getId()}
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Teacher does not belong to your institute for ids: " + crossInstituteTeacher.getId()));

        mockMvc.perform(post("/api/v1/institute-admin/batches/{batchId}/teachers", batch.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "teacherIds", new Long[]{studentOne.getId()}
                        ))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Teacher role mismatch for ids: " + studentOne.getId()));
    }

    @Test
    void nonInstituteAdminShouldBeForbiddenFromManagingBatchMembership() throws Exception {
        String teacherToken = loginAndGetToken("teacher1@abc.com", "Teacher@123");

        mockMvc.perform(post("/api/v1/institute-admin/batches/{batchId}/teachers", batch.getId())
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "teacherIds", new Long[]{teacherTwo.getId()}
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    private User user(
            Institute institute,
            String firstName,
            String lastName,
            String email,
            RoleType role,
            Status status,
            String password) {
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

    private BatchTeacher batchTeacher(Batch batch, User teacher) {
        BatchTeacher batchTeacher = new BatchTeacher();
        batchTeacher.setBatch(batch);
        batchTeacher.setTeacher(teacher);
        return batchTeacher;
    }

    private BatchStudent batchStudent(Batch batch, User student) {
        BatchStudent batchStudent = new BatchStudent();
        batchStudent.setBatch(batch);
        batchStudent.setStudent(student);
        return batchStudent;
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
