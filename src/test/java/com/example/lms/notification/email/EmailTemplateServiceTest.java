package com.example.lms.notification.email;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.enums.Status;
import com.example.lms.config.FrontendProperties;
import com.example.lms.institute.entity.Institute;
import com.example.lms.user.entity.User;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EmailTemplateServiceTest {

    private EmailTemplateService emailTemplateService;
    private Institute institute;

    @BeforeEach
    void setUp() {
        FrontendProperties frontendProperties = new FrontendProperties();
        frontendProperties.setBaseUrl("https://lms.test.example.com");
        emailTemplateService = new EmailTemplateService(frontendProperties);

        institute = Institute.builder()
                .id(1L)
                .name("Code Vibe Institute")
                .code("CVI001")
                .email("contact@codevibe.test")
                .phone("9999999999")
                .address("Hyderabad")
                .status(Status.ACTIVE)
                .build();
    }

    @Test
    void welcomeUserShouldIncludeTemporaryPasswordWhenAvailable() {
        User user = user(10L, "Anita", "Admin", "anita@codevibe.test", RoleType.INSTITUTE_ADMIN);

        EmailContent content = emailTemplateService.welcomeUser(user, "Temp@1234");

        assertThat(content.subject()).isEqualTo(EmailSubjectConstants.WELCOME);
        assertThat(content.body()).contains("Hello Anita Admin,");
        assertThat(content.body()).contains("LMS URL: https://lms.test.example.com");
        assertThat(content.body()).contains("Login Email: anita@codevibe.test");
        assertThat(content.body()).contains("Temporary Password: Temp@1234");
        assertThat(content.body()).contains("Profile section");
    }

    @Test
    void welcomeUserShouldOmitTemporaryPasswordWhenUnavailable() {
        User user = user(11L, "Ravi", "Student", "ravi@codevibe.test", RoleType.STUDENT);

        EmailContent content = emailTemplateService.welcomeUser(user, " ");

        assertThat(content.body()).doesNotContain("Temporary Password:");
        assertThat(content.body()).contains("Login Email: ravi@codevibe.test");
    }

    @Test
    void studentAssignedToBatchShouldIncludeAcademicContext() {
        Course course = Course.builder()
                .id(20L)
                .institute(institute)
                .title("Java Full Stack")
                .build();
        Batch batch = Batch.builder()
                .id(30L)
                .institute(institute)
                .course(course)
                .name("May Morning Batch")
                .build();
        User student = user(40L, "Meera", "Student", "meera@codevibe.test", RoleType.STUDENT);
        User teacher = user(50L, "Priya", "Teacher", "priya@codevibe.test", RoleType.TEACHER);

        EmailContent content = emailTemplateService.studentAssignedToBatch(student, batch, List.of(teacher));

        assertThat(content.subject()).isEqualTo(EmailSubjectConstants.STUDENT_BATCH_ASSIGNED);
        assertThat(content.body()).contains("Student Name: Meera Student");
        assertThat(content.body()).contains("Course Name: Java Full Stack");
        assertThat(content.body()).contains("Batch/Class Name: May Morning Batch");
        assertThat(content.body()).contains("Teacher Name: Priya Teacher");
    }

    private User user(Long id, String firstName, String lastName, String email, RoleType role) {
        return User.builder()
                .id(id)
                .institute(institute)
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .phone("9999999999")
                .role(role)
                .status(Status.ACTIVE)
                .build();
    }
}
