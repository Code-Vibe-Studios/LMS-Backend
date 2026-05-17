package com.example.lms.academic.assessment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentOption;
import com.example.lms.academic.assessment.entity.AssessmentQuestion;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.enums.AssessmentType;
import com.example.lms.academic.assessment.enums.ResultPublishMode;
import com.example.lms.academic.assessment.repository.AssessmentQuestionRepository;
import com.example.lms.academic.assessment.repository.AssessmentRepository;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.entity.BatchStudent;
import com.example.lms.academic.batch.entity.BatchTeacher;
import com.example.lms.academic.batch.repository.BatchRepository;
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
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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
class AssessmentFlowIntegrationTest {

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
    private AssessmentRepository assessmentRepository;

    @Autowired
    private AssessmentQuestionRepository assessmentQuestionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void studentAttemptFlowAndTeacherPublishResultShouldWorkOnNewEndpoints() throws Exception {
        Institute institute = instituteRepository.save(Institute.builder()
                .name("Assessment Institute")
                .code("ASI001")
                .email("contact@asi.test")
                .phone("9876543210")
                .address("Hyderabad")
                .status(Status.ACTIVE)
                .build());

        User teacher = userRepository.save(User.builder()
                .institute(institute)
                .firstName("Tina")
                .lastName("Teacher")
                .email("tina.teacher@asi.test")
                .phone("9999999901")
                .password(passwordEncoder.encode("Teacher@123"))
                .role(RoleType.TEACHER)
                .status(Status.ACTIVE)
                .build());
        User student = userRepository.save(User.builder()
                .institute(institute)
                .firstName("Sam")
                .lastName("Student")
                .email("sam.student@asi.test")
                .phone("9999999902")
                .password(passwordEncoder.encode("Student@123"))
                .role(RoleType.STUDENT)
                .status(Status.ACTIVE)
                .build());

        Course course = courseRepository.save(Course.builder()
                .institute(institute)
                .title("Java Fundamentals")
                .description("Java")
                .category("Programming")
                .thumbnailUrl("https://cdn.example.com/java.png")
                .status(CourseStatus.PUBLISHED)
                .build());
        Batch batch = batchRepository.save(Batch.builder()
                .institute(institute)
                .course(course)
                .name("Batch 1")
                .startDate(LocalDate.now().minusDays(10))
                .endDate(LocalDate.now().plusDays(20))
                .status(Status.ACTIVE)
                .build());

        BatchTeacher batchTeacher = new BatchTeacher();
        batchTeacher.setBatch(batch);
        batchTeacher.setTeacher(teacher);
        batchTeacherRepository.save(batchTeacher);

        BatchStudent batchStudent = new BatchStudent();
        batchStudent.setBatch(batch);
        batchStudent.setStudent(student);
        batchStudentRepository.save(batchStudent);

        Assessment assessment = assessmentRepository.save(Assessment.builder()
                .institute(institute)
                .course(course)
                .batch(batch)
                .createdByUser(teacher)
                .title("Module Quiz 1")
                .description("Quiz")
                .instructions("Attempt all questions")
                .type(AssessmentType.QUIZ)
                .totalMarks(new BigDecimal("10.00"))
                .passMarks(new BigDecimal("4.00"))
                .durationMinutes(30)
                .startAt(Instant.now().minusSeconds(600))
                .endAt(Instant.now().plusSeconds(3600))
                .maxAttempts(1)
                .allowLateSubmission(false)
                .shuffleQuestions(false)
                .shuffleOptions(false)
                .resultPublishMode(ResultPublishMode.MANUAL_RELEASE)
                .status(AssessmentStatus.PUBLISHED)
                .build());

        AssessmentQuestion question = AssessmentQuestion.builder()
                .assessment(assessment)
                .questionText("Java is a ?")
                .questionType(com.example.lms.academic.assessment.enums.AssessmentQuestionType.SINGLE_CHOICE)
                .marks(new BigDecimal("10.00"))
                .negativeMarks(BigDecimal.ZERO)
                .sortOrder(1)
                .requiredFlag(true)
                .build();
        question.replaceOptions(List.of(
                AssessmentOption.builder().optionText("Programming Language").correct(true).sortOrder(1).build(),
                AssessmentOption.builder().optionText("Operating System").correct(false).sortOrder(2).build()
        ));
        AssessmentQuestion savedQuestion = assessmentQuestionRepository.save(question);
        Long correctOptionId = savedQuestion.getOptions().stream()
                .filter(AssessmentOption::isCorrect)
                .findFirst()
                .orElseThrow()
                .getId();

        String teacherToken = loginAndGetToken("tina.teacher@asi.test", "Teacher@123");
        String studentToken = loginAndGetToken("sam.student@asi.test", "Student@123");

        String startResponse = mockMvc.perform(post("/api/v1/student/assessments/{assessmentId}/start", assessment.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();
        Long attemptId = objectMapper.readTree(startResponse).path("data").path("attemptId").asLong();

        mockMvc.perform(post("/api/v1/student/attempts/{attemptId}/save-answer", attemptId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "questionId", savedQuestion.getId(),
                                "selectedOptionIds", List.of(correctOptionId)
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Answer saved successfully"));

        mockMvc.perform(post("/api/v1/student/attempts/{attemptId}/submit", attemptId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Assessment submitted successfully"));

        mockMvc.perform(get("/api/v1/teacher/assessment-attempts/{attemptId}", attemptId)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attemptId").value(attemptId));

        mockMvc.perform(post("/api/v1/teacher/results/{attemptId}/publish", attemptId)
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("notifyStudent", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Assessment result published successfully"));

        mockMvc.perform(get("/api/v1/student/results/{attemptId}", attemptId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attemptId").value(attemptId))
                .andExpect(jsonPath("$.data.resultStatus").value("PASS"));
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
