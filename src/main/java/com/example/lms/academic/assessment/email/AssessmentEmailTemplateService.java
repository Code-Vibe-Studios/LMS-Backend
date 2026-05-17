package com.example.lms.academic.assessment.email;

import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import com.example.lms.config.FrontendProperties;
import com.example.lms.notification.email.EmailContent;
import com.example.lms.notification.email.EmailSubjectConstants;
import com.example.lms.user.entity.User;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AssessmentEmailTemplateService {

    private final FrontendProperties frontendProperties;

    @Value("${app.frontend-base-url:}")
    private String legacyFrontendBaseUrl;

    public EmailContent assessmentPublished(Assessment assessment, String customMessage) {
        String subject = "New assessment published: " + safe(assessment == null ? null : assessment.getTitle());
        List<String> lines = new ArrayList<>();
        lines.add("Hello,");
        lines.add("");
        lines.add("A new assessment has been published.");
        lines.add("");
        appendAssessmentCore(lines, assessment);
        appendCustomMessage(lines, customMessage);
        addFooter(lines);
        return new EmailContent(StringUtils.hasText(subject) ? subject : EmailSubjectConstants.ASSESSMENT_PUBLISHED, join(lines));
    }

    public EmailContent assessmentScheduleUpdated(
            Assessment assessment,
            Instant oldStartAt,
            Instant oldEndAt,
            Integer oldDurationMinutes,
            String customMessage) {
        List<String> lines = new ArrayList<>();
        lines.add("Hello,");
        lines.add("");
        lines.add("Assessment schedule has been updated.");
        lines.add("");
        lines.add("Assessment: " + safe(assessment == null ? null : assessment.getTitle()));
        lines.add("Course Name: " + safe(assessment == null || assessment.getCourse() == null ? null : assessment.getCourse().getTitle()));
        lines.add("Batch/Class Name: " + safe(assessment == null || assessment.getBatch() == null ? null : assessment.getBatch().getName()));
        lines.add("Old Start At: " + formatInstant(oldStartAt));
        lines.add("Old End At: " + formatInstant(oldEndAt));
        lines.add("Old Duration (minutes): " + safeNumber(oldDurationMinutes));
        lines.add("New Start At: " + formatInstant(assessment == null ? null : assessment.getStartAt()));
        lines.add("New End At: " + formatInstant(assessment == null ? null : assessment.getEndAt()));
        lines.add("New Duration (minutes): " + safeNumber(assessment == null ? null : assessment.getDurationMinutes()));
        lines.add("LMS URL: " + frontendUrl());
        appendCustomMessage(lines, customMessage);
        addFooter(lines);
        return new EmailContent(EmailSubjectConstants.ASSESSMENT_SCHEDULE_UPDATED, join(lines));
    }

    public EmailContent assessmentClosed(Assessment assessment, String customMessage) {
        List<String> lines = new ArrayList<>();
        lines.add("Hello,");
        lines.add("");
        lines.add("Assessment is now closed.");
        lines.add("");
        lines.add("Assessment: " + safe(assessment == null ? null : assessment.getTitle()));
        lines.add("Course Name: " + safe(assessment == null || assessment.getCourse() == null ? null : assessment.getCourse().getTitle()));
        lines.add("Batch/Class Name: " + safe(assessment == null || assessment.getBatch() == null ? null : assessment.getBatch().getName()));
        lines.add("Closed At: " + formatInstant(Instant.now()));
        lines.add("LMS URL: " + frontendUrl());
        lines.add("You can check the platform for result visibility.");
        appendCustomMessage(lines, customMessage);
        addFooter(lines);
        return new EmailContent(EmailSubjectConstants.ASSESSMENT_CLOSED, join(lines));
    }

    public EmailContent manualEvaluationPending(Assessment assessment, AssessmentAttempt attempt) {
        String studentName = fullName(attempt == null ? null : attempt.getStudent());
        List<String> lines = new ArrayList<>();
        lines.add("Hello,");
        lines.add("");
        lines.add("Manual evaluation is pending for an assessment submission.");
        lines.add("");
        lines.add("Assessment: " + safe(assessment == null ? null : assessment.getTitle()));
        lines.add("Course Name: " + safe(assessment == null || assessment.getCourse() == null ? null : assessment.getCourse().getTitle()));
        lines.add("Batch/Class Name: " + safe(assessment == null || assessment.getBatch() == null ? null : assessment.getBatch().getName()));
        lines.add("Student Name: " + safe(studentName));
        lines.add("Attempt Number: " + safeNumber(attempt == null ? null : attempt.getAttemptNumber()));
        lines.add("LMS URL: " + frontendUrl());
        addFooter(lines);
        return new EmailContent(
                EmailSubjectConstants.MANUAL_EVALUATION_PENDING + ": " + safe(assessment == null ? null : assessment.getTitle()),
                join(lines));
    }

    public EmailContent resultPublished(AssessmentResult result, String customMessage) {
        Assessment assessment = result == null ? null : result.getAssessment();
        List<String> lines = new ArrayList<>();
        lines.add("Hello " + fullName(result == null ? null : result.getStudent()) + ",");
        lines.add("");
        lines.add("Your assessment result has been published.");
        lines.add("");
        lines.add("Assessment: " + safe(assessment == null ? null : assessment.getTitle()));
        lines.add("Score: " + safeDecimal(result == null ? null : result.getObtainedMarks()));
        lines.add("Total Marks: " + safeDecimal(result == null ? null : result.getTotalMarks()));
        lines.add("Percentage: " + safeDecimal(result == null ? null : result.getPercentage()));
        lines.add("Pass: " + (result != null && Boolean.TRUE.equals(result.getPassed()) ? "Yes" : "No"));
        if (StringUtils.hasText(result == null ? null : result.getOverallFeedback())) {
            lines.add("Teacher Feedback: " + result.getOverallFeedback().trim());
        }
        lines.add("LMS URL: " + frontendUrl());
        appendCustomMessage(lines, customMessage);
        addFooter(lines);
        return new EmailContent(
                "Your result is published: " + safe(assessment == null ? null : assessment.getTitle()),
                join(lines));
    }

    public EmailContent reminder(Assessment assessment, boolean beforeStart, String customMessage) {
        List<String> lines = new ArrayList<>();
        lines.add("Hello,");
        lines.add("");
        lines.add(beforeStart
                ? "Reminder: Your assessment will start soon."
                : "Reminder: Your assessment will end soon.");
        lines.add("");
        appendAssessmentCore(lines, assessment);
        appendCustomMessage(lines, customMessage);
        addFooter(lines);
        return new EmailContent(EmailSubjectConstants.ASSESSMENT_REMINDER, join(lines));
    }

    private void appendAssessmentCore(List<String> lines, Assessment assessment) {
        lines.add("Assessment: " + safe(assessment == null ? null : assessment.getTitle()));
        lines.add("Course Name: " + safe(assessment == null || assessment.getCourse() == null ? null : assessment.getCourse().getTitle()));
        lines.add("Batch/Class Name: " + safe(assessment == null || assessment.getBatch() == null ? null : assessment.getBatch().getName()));
        lines.add("Start At: " + formatInstant(assessment == null ? null : assessment.getStartAt()));
        lines.add("End At: " + formatInstant(assessment == null ? null : assessment.getEndAt()));
        lines.add("Duration (minutes): " + safeNumber(assessment == null ? null : assessment.getDurationMinutes()));
        lines.add("LMS URL: " + frontendUrl());
    }

    private void appendCustomMessage(List<String> lines, String customMessage) {
        if (!StringUtils.hasText(customMessage)) {
            return;
        }
        lines.add("");
        lines.add("Message:");
        lines.add(customMessage.trim());
    }

    private void addFooter(List<String> lines) {
        lines.add("");
        lines.add("Regards,");
        lines.add("LMS Team");
    }

    private String frontendUrl() {
        if (StringUtils.hasText(legacyFrontendBaseUrl)) {
            return legacyFrontendBaseUrl.trim();
        }
        return safe(frontendProperties.getBaseUrl());
    }

    private String safe(String value) {
        return StringUtils.hasText(value) ? value.trim() : "Not available";
    }

    private String safeNumber(Number value) {
        return value == null ? "Not available" : String.valueOf(value);
    }

    private String safeDecimal(BigDecimal value) {
        return value == null ? "Not available" : value.stripTrailingZeros().toPlainString();
    }

    private String formatInstant(Instant instant) {
        return instant == null ? "Not available" : DateTimeFormatter.ISO_INSTANT.format(instant);
    }

    private String join(List<String> lines) {
        return String.join(System.lineSeparator(), lines);
    }

    private String fullName(User user) {
        if (user == null) {
            return "there";
        }
        String fullName = ((user.getFirstName() == null ? "" : user.getFirstName())
                + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return StringUtils.hasText(fullName) ? fullName : "there";
    }
}
