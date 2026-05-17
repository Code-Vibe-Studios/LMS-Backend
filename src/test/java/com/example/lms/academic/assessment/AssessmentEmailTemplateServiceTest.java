package com.example.lms.academic.assessment;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.lms.academic.assessment.email.AssessmentEmailTemplateService;
import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.config.FrontendProperties;
import com.example.lms.institute.entity.Institute;
import com.example.lms.notification.email.EmailContent;
import com.example.lms.user.entity.User;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class AssessmentEmailTemplateServiceTest {

    private AssessmentEmailTemplateService templateService;

    @BeforeEach
    void setUp() {
        FrontendProperties frontendProperties = new FrontendProperties();
        frontendProperties.setBaseUrl("https://lms.test.example.com");
        templateService = new AssessmentEmailTemplateService(frontendProperties);
        ReflectionTestUtils.setField(templateService, "legacyFrontendBaseUrl", "https://lms.test.example.com");
    }

    @Test
    void publishedTemplateShouldIncludeScheduleAndCustomMessage() {
        Assessment assessment = assessment();

        EmailContent content = templateService.assessmentPublished(assessment, "Prepare before the deadline.");

        assertThat(content.subject()).contains("New assessment published");
        assertThat(content.body()).contains("Assessment: Unit Test Quiz");
        assertThat(content.body()).contains("Course Name: Java");
        assertThat(content.body()).contains("Batch/Class Name: Batch A");
        assertThat(content.body()).contains("Start At:");
        assertThat(content.body()).contains("End At:");
        assertThat(content.body()).contains("Prepare before the deadline.");
        assertThat(content.body()).contains("https://lms.test.example.com");
    }

    @Test
    void resultTemplateShouldIncludeScoreAndFeedback() {
        Assessment assessment = assessment();
        User student = User.builder().firstName("Riya").lastName("Student").build();
        AssessmentResult result = AssessmentResult.builder()
                .assessment(assessment)
                .student(student)
                .obtainedMarks(new BigDecimal("78.00"))
                .totalMarks(new BigDecimal("100.00"))
                .percentage(new BigDecimal("78.00"))
                .passed(true)
                .overallFeedback("Good progress.")
                .build();

        EmailContent content = templateService.resultPublished(result, "Keep practicing.");

        assertThat(content.subject()).contains("Your result is published");
        assertThat(content.body()).contains("Score: 78");
        assertThat(content.body()).contains("Percentage: 78");
        assertThat(content.body()).contains("Pass: Yes");
        assertThat(content.body()).contains("Teacher Feedback: Good progress.");
        assertThat(content.body()).contains("Keep practicing.");
    }

    private Assessment assessment() {
        Institute institute = Institute.builder().id(1L).name("Code Vibe").build();
        Course course = Course.builder().id(2L).institute(institute).title("Java").build();
        Batch batch = Batch.builder().id(3L).institute(institute).course(course).name("Batch A").build();
        return Assessment.builder()
                .id(4L)
                .institute(institute)
                .course(course)
                .batch(batch)
                .title("Unit Test Quiz")
                .durationMinutes(60)
                .startAt(Instant.parse("2026-05-20T10:00:00Z"))
                .endAt(Instant.parse("2026-05-20T11:00:00Z"))
                .build();
    }
}
