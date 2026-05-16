package com.example.lms.notification.email;

import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.content.entity.CourseContent;
import com.example.lms.academic.liveclass.entity.LiveClassRecording;
import com.example.lms.academic.liveclass.entity.LiveClassSession;
import com.example.lms.common.enums.Status;
import com.example.lms.config.FrontendProperties;
import com.example.lms.user.entity.User;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final FrontendProperties frontendProperties;

    public EmailContent welcomeUser(User user, String temporaryPassword) {
        List<String> lines = new ArrayList<>();
        lines.add(greeting(user));
        lines.add("");
        lines.add("Your LMS account has been created.");
        lines.add("");
        lines.add("LMS URL: " + lmsUrl());
        lines.add("Login Email: " + value(email(user)));
        if (StringUtils.hasText(temporaryPassword)) {
            lines.add("Temporary Password: " + temporaryPassword.trim());
        }
        lines.add("");
        lines.add("Please login and change your password from the Profile section immediately.");
        lines.add("");
        lines.add("Regards,");
        lines.add("LMS Team");
        return new EmailContent(EmailSubjectConstants.WELCOME, body(lines));
    }

    public EmailContent accountStatusChanged(User user, Status status) {
        String statusLabel = status == null ? "updated" : status.name().toLowerCase();
        List<String> lines = List.of(
                greeting(user),
                "",
                "Your LMS account status has been " + statusLabel + ".",
                "",
                "LMS URL: " + lmsUrl(),
                "",
                "Regards,",
                "LMS Team"
        );
        return new EmailContent(EmailSubjectConstants.ACCOUNT_STATUS_UPDATED, body(lines));
    }

    public EmailContent studentAssignedToBatch(User student, Batch batch, List<User> teachers) {
        List<String> lines = new ArrayList<>();
        lines.add(greeting(student));
        lines.add("");
        lines.add("You have been assigned to a class in LMS.");
        lines.add("");
        lines.add("Student Name: " + fullName(student));
        lines.add("Course Name: " + courseName(batch));
        lines.add("Batch/Class Name: " + batchName(batch));
        String teacherNames = joinNames(teachers);
        if (StringUtils.hasText(teacherNames)) {
            lines.add("Teacher Name: " + teacherNames);
        }
        lines.add("LMS URL: " + lmsUrl());
        lines.add("");
        lines.add("Regards,");
        lines.add("LMS Team");
        return new EmailContent(EmailSubjectConstants.STUDENT_BATCH_ASSIGNED, body(lines));
    }

    public EmailContent teacherAssignedToBatch(User teacher, Batch batch) {
        List<String> lines = List.of(
                greeting(teacher),
                "",
                "You have been assigned to a class in LMS.",
                "",
                "Teacher Name: " + fullName(teacher),
                "Course Name: " + courseName(batch),
                "Batch/Class Name: " + batchName(batch),
                "LMS URL: " + lmsUrl(),
                "",
                "Regards,",
                "LMS Team"
        );
        return new EmailContent(EmailSubjectConstants.TEACHER_BATCH_ASSIGNED, body(lines));
    }

    public EmailContent studentRemovedFromBatch(User student, Batch batch) {
        return removedFromBatch(student, batch);
    }

    public EmailContent teacherRemovedFromBatch(User teacher, Batch batch) {
        return removedFromBatch(teacher, batch);
    }

    public EmailContent courseContentAvailable(CourseContent content) {
        List<String> lines = List.of(
                "Hello,",
                "",
                "New course content is available in LMS.",
                "",
                "Title: " + value(content == null ? null : content.getTitle()),
                "Course Name: " + value(content == null || content.getCourse() == null ? null : content.getCourse().getTitle()),
                "Batch/Class Name: " + value(content == null || content.getBatch() == null ? null : content.getBatch().getName()),
                "LMS URL: " + lmsUrl(),
                "",
                "Regards,",
                "LMS Team"
        );
        return new EmailContent(EmailSubjectConstants.COURSE_CONTENT_AVAILABLE, body(lines));
    }

    public EmailContent liveClassScheduled(LiveClassSession session) {
        List<String> lines = liveClassLines(
                session,
                "A live class has been scheduled in LMS.",
                true
        );
        return new EmailContent(EmailSubjectConstants.LIVE_CLASS_SCHEDULED, body(lines));
    }

    public EmailContent liveClassCancelled(LiveClassSession session) {
        List<String> lines = liveClassLines(
                session,
                "A scheduled live class has been cancelled.",
                false
        );
        return new EmailContent(EmailSubjectConstants.LIVE_CLASS_CANCELLED, body(lines));
    }

    public EmailContent recordingAvailable(LiveClassSession session, LiveClassRecording recording) {
        List<String> lines = new ArrayList<>();
        lines.add("Hello,");
        lines.add("");
        lines.add("A live class recording is now available in LMS.");
        lines.add("");
        lines.add("Live Class: " + value(session == null ? null : session.getTitle()));
        lines.add("Course Name: " + value(session == null || session.getCourse() == null ? null : session.getCourse().getTitle()));
        lines.add("Batch/Class Name: " + value(session == null || session.getBatch() == null ? null : session.getBatch().getName()));
        if (recording != null && recording.getAvailableAt() != null) {
            lines.add("Available At: " + formatInstant(recording.getAvailableAt()));
        }
        lines.add("LMS URL: " + lmsUrl());
        lines.add("");
        lines.add("Regards,");
        lines.add("LMS Team");
        return new EmailContent(EmailSubjectConstants.RECORDING_AVAILABLE, body(lines));
    }

    public EmailContent assessmentPublished(Assessment assessment) {
        List<String> lines = new ArrayList<>();
        lines.add("Hello,");
        lines.add("");
        lines.add("A new assessment has been published in LMS.");
        lines.add("");
        lines.add("Assessment: " + value(assessment == null ? null : assessment.getTitle()));
        lines.add("Course Name: " + value(assessment == null || assessment.getCourse() == null ? null : assessment.getCourse().getTitle()));
        lines.add("Batch/Class Name: " + value(assessment == null || assessment.getBatch() == null ? null : assessment.getBatch().getName()));
        lines.add("Start At: " + formatInstant(assessment == null ? null : assessment.getStartAt()));
        lines.add("End At: " + formatInstant(assessment == null ? null : assessment.getEndAt()));
        lines.add("LMS URL: " + lmsUrl());
        lines.add("");
        lines.add("Regards,");
        lines.add("LMS Team");
        return new EmailContent(EmailSubjectConstants.ASSESSMENT_PUBLISHED, body(lines));
    }

    public EmailContent assessmentResultPublished(AssessmentResult result) {
        Assessment assessment = result == null ? null : result.getAssessment();
        List<String> lines = new ArrayList<>();
        lines.add(greeting(result == null ? null : result.getStudent()));
        lines.add("");
        lines.add("Your assessment result has been published in LMS.");
        lines.add("");
        lines.add("Assessment: " + value(assessment == null ? null : assessment.getTitle()));
        lines.add("Obtained Marks: " + decimal(result == null ? null : result.getObtainedMarks()));
        lines.add("Total Marks: " + decimal(result == null ? null : result.getTotalMarks()));
        lines.add("Percentage: " + decimal(result == null ? null : result.getPercentage()));
        if (result != null && result.getResultStatus() != null) {
            lines.add("Result Status: " + result.getResultStatus().name());
        }
        lines.add("LMS URL: " + lmsUrl());
        lines.add("");
        lines.add("Regards,");
        lines.add("LMS Team");
        return new EmailContent(EmailSubjectConstants.ASSESSMENT_RESULT_PUBLISHED, body(lines));
    }

    private EmailContent removedFromBatch(User user, Batch batch) {
        List<String> lines = List.of(
                greeting(user),
                "",
                "Your LMS class assignment has been updated.",
                "",
                "Course Name: " + courseName(batch),
                "Batch/Class Name: " + batchName(batch),
                "LMS URL: " + lmsUrl(),
                "",
                "Regards,",
                "LMS Team"
        );
        return new EmailContent(EmailSubjectConstants.BATCH_REMOVED, body(lines));
    }

    private List<String> liveClassLines(LiveClassSession session, String intro, boolean includeJoinInstruction) {
        List<String> lines = new ArrayList<>();
        lines.add("Hello,");
        lines.add("");
        lines.add(intro);
        lines.add("");
        lines.add("Live Class: " + value(session == null ? null : session.getTitle()));
        lines.add("Course Name: " + value(session == null || session.getCourse() == null ? null : session.getCourse().getTitle()));
        lines.add("Batch/Class Name: " + value(session == null || session.getBatch() == null ? null : session.getBatch().getName()));
        lines.add("Teacher Name: " + fullName(session == null ? null : session.getHostTeacher()));
        lines.add("Scheduled Start: " + formatInstant(session == null ? null : session.getScheduledStartAt()));
        lines.add("Scheduled End: " + formatInstant(session == null ? null : session.getScheduledEndAt()));
        lines.add("LMS URL: " + lmsUrl());
        if (includeJoinInstruction) {
            lines.add("");
            lines.add("Please login to LMS to join the class at the scheduled time.");
        }
        lines.add("");
        lines.add("Regards,");
        lines.add("LMS Team");
        return lines;
    }

    private String greeting(User user) {
        return "Hello " + fullName(user) + ",";
    }

    private String fullName(User user) {
        if (user == null) {
            return "there";
        }
        String firstName = user.getFirstName() == null ? "" : user.getFirstName().trim();
        String lastName = user.getLastName() == null ? "" : user.getLastName().trim();
        String fullName = (firstName + " " + lastName).trim();
        return StringUtils.hasText(fullName) ? fullName : "there";
    }

    private String joinNames(List<User> users) {
        if (users == null || users.isEmpty()) {
            return null;
        }
        return users.stream()
                .map(this::fullName)
                .filter(name -> StringUtils.hasText(name) && !"there".equals(name))
                .distinct()
                .reduce((first, second) -> first + ", " + second)
                .orElse(null);
    }

    private String courseName(Batch batch) {
        return value(batch == null || batch.getCourse() == null ? null : batch.getCourse().getTitle());
    }

    private String batchName(Batch batch) {
        return value(batch == null ? null : batch.getName());
    }

    private String email(User user) {
        return user == null ? null : user.getEmail();
    }

    private String lmsUrl() {
        return value(frontendProperties.getBaseUrl());
    }

    private String formatInstant(Instant instant) {
        return instant == null ? "Not specified" : DateTimeFormatter.ISO_INSTANT.format(instant);
    }

    private String decimal(BigDecimal value) {
        return value == null ? "Not available" : value.stripTrailingZeros().toPlainString();
    }

    private String value(String value) {
        return StringUtils.hasText(value) ? value.trim() : "Not available";
    }

    private String body(List<String> lines) {
        return String.join(System.lineSeparator(), lines);
    }
}
