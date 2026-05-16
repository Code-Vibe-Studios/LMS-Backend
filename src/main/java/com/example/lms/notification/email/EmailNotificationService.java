package com.example.lms.notification.email;

import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.content.entity.CourseContent;
import com.example.lms.academic.liveclass.entity.LiveClassRecording;
import com.example.lms.academic.liveclass.entity.LiveClassSession;
import com.example.lms.common.enums.Status;
import com.example.lms.user.entity.User;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmailNotificationService {

    private final EmailService emailService;
    private final EmailTemplateService emailTemplateService;

    public void notifyUserCreated(User user, String temporaryPassword) {
        runSafely("welcome", () -> scheduleDispatch(toDispatch(
                user,
                instituteId(user),
                emailTemplateService.welcomeUser(user, temporaryPassword),
                "welcome"
        )));
    }

    public void notifyUserStatusChanged(User user, Status status) {
        runSafely("account status", () -> scheduleDispatch(toDispatch(
                user,
                instituteId(user),
                emailTemplateService.accountStatusChanged(user, status),
                "account status"
        )));
    }

    public void notifyStudentAssignedToBatch(User student, Batch batch, List<User> teachers) {
        runSafely("student batch assignment", () -> scheduleDispatch(toDispatch(
                student,
                instituteId(batch),
                emailTemplateService.studentAssignedToBatch(student, batch, teachers),
                "student batch assignment"
        )));
    }

    public void notifyTeacherAssignedToBatch(User teacher, Batch batch) {
        runSafely("teacher batch assignment", () -> scheduleDispatch(toDispatch(
                teacher,
                instituteId(batch),
                emailTemplateService.teacherAssignedToBatch(teacher, batch),
                "teacher batch assignment"
        )));
    }

    public void notifyStudentRemovedFromBatch(User student, Batch batch) {
        runSafely("student batch removal", () -> scheduleDispatch(toDispatch(
                student,
                instituteId(batch),
                emailTemplateService.studentRemovedFromBatch(student, batch),
                "student batch removal"
        )));
    }

    public void notifyTeacherRemovedFromBatch(User teacher, Batch batch) {
        runSafely("teacher batch removal", () -> scheduleDispatch(toDispatch(
                teacher,
                instituteId(batch),
                emailTemplateService.teacherRemovedFromBatch(teacher, batch),
                "teacher batch removal"
        )));
    }

    public void notifyCourseContentAvailable(CourseContent content, List<User> students) {
        runSafely("course content", () -> {
            EmailContent emailContent = emailTemplateService.courseContentAvailable(content);
            scheduleDispatches(toDispatches(students, instituteId(content), emailContent, "course content"));
        });
    }

    public void notifyLiveClassScheduled(LiveClassSession session, List<User> students, List<User> teachers) {
        runSafely("live class scheduled", () -> {
            EmailContent emailContent = emailTemplateService.liveClassScheduled(session);
            List<EmailDispatch> dispatches = new ArrayList<>();
            dispatches.addAll(toDispatches(students, instituteId(session), emailContent, "live class scheduled student"));
            dispatches.addAll(toDispatches(teachers, instituteId(session), emailContent, "live class scheduled teacher"));
            scheduleDispatches(dispatches);
        });
    }

    public void notifyLiveClassCancelled(LiveClassSession session, List<User> students, List<User> teachers) {
        runSafely("live class cancelled", () -> {
            EmailContent emailContent = emailTemplateService.liveClassCancelled(session);
            List<EmailDispatch> dispatches = new ArrayList<>();
            dispatches.addAll(toDispatches(students, instituteId(session), emailContent, "live class cancelled student"));
            dispatches.addAll(toDispatches(teachers, instituteId(session), emailContent, "live class cancelled teacher"));
            scheduleDispatches(dispatches);
        });
    }

    public void notifyRecordingAvailable(LiveClassSession session, LiveClassRecording recording, List<User> students) {
        runSafely("recording available", () -> {
            EmailContent emailContent = emailTemplateService.recordingAvailable(session, recording);
            scheduleDispatches(toDispatches(students, instituteId(session), emailContent, "recording available"));
        });
    }

    public void notifyAssessmentPublished(Assessment assessment, List<User> students) {
        runSafely("assessment published", () -> {
            EmailContent emailContent = emailTemplateService.assessmentPublished(assessment);
            scheduleDispatches(toDispatches(students, instituteId(assessment), emailContent, "assessment published"));
        });
    }

    public void notifyAssessmentResultPublished(AssessmentResult result) {
        runSafely("assessment result", () -> scheduleDispatch(toDispatch(
                result == null ? null : result.getStudent(),
                instituteId(result == null ? null : result.getAssessment()),
                emailTemplateService.assessmentResultPublished(result),
                "assessment result"
        )));
    }

    private List<EmailDispatch> toDispatches(
            List<User> users,
            Long instituteId,
            EmailContent emailContent,
            String context) {
        if (users == null || users.isEmpty()) {
            return List.of();
        }

        Map<String, EmailDispatch> dispatchByEmail = new LinkedHashMap<>();
        for (User user : users) {
            EmailDispatch dispatch = toDispatch(user, instituteId, emailContent, context);
            if (dispatch != null) {
                dispatchByEmail.putIfAbsent(dispatch.to().toLowerCase(), dispatch);
            }
        }
        return new ArrayList<>(dispatchByEmail.values());
    }

    private EmailDispatch toDispatch(User user, Long expectedInstituteId, EmailContent emailContent, String context) {
        if (user == null) {
            log.warn("Skipping {} email because recipient user is missing", context);
            return null;
        }
        if (!StringUtils.hasText(user.getEmail())) {
            log.warn("Skipping {} email because recipient email is missing userId={}", context, user.getId());
            return null;
        }
        Long userInstituteId = instituteId(user);
        if (expectedInstituteId != null && !Objects.equals(expectedInstituteId, userInstituteId)) {
            log.warn(
                    "Skipping {} email because recipient userId={} belongs to instituteId={} but expected instituteId={}",
                    context,
                    user.getId(),
                    userInstituteId,
                    expectedInstituteId
            );
            return null;
        }
        if (emailContent == null || !StringUtils.hasText(emailContent.subject())) {
            log.warn("Skipping {} email to userId={} because email content is incomplete", context, user.getId());
            return null;
        }
        return new EmailDispatch(user.getEmail().trim(), emailContent.subject(), emailContent.body(), context);
    }

    private void scheduleDispatches(List<EmailDispatch> dispatches) {
        List<EmailDispatch> validDispatches = dispatches == null ? List.of() : dispatches.stream()
                .filter(Objects::nonNull)
                .toList();
        if (validDispatches.isEmpty()) {
            return;
        }

        Runnable sendTask = () -> validDispatches.forEach(dispatch -> {
            try {
                emailService.sendEmail(dispatch.to(), dispatch.subject(), dispatch.body());
            } catch (Exception exception) {
                log.error(
                        "Email notification failed context={} to={} subject={}",
                        dispatch.context(),
                        dispatch.to(),
                        dispatch.subject(),
                        exception
                );
            }
        });

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sendTask.run();
                }
            });
        } else {
            sendTask.run();
        }
    }

    private void scheduleDispatch(EmailDispatch dispatch) {
        if (dispatch != null) {
            scheduleDispatches(List.of(dispatch));
        }
    }

    private void runSafely(String context, Runnable action) {
        try {
            action.run();
        } catch (Exception exception) {
            log.error("Email notification setup failed context={}", context, exception);
        }
    }

    private Long instituteId(User user) {
        return user == null || user.getInstitute() == null ? null : user.getInstitute().getId();
    }

    private Long instituteId(Batch batch) {
        return batch == null || batch.getInstitute() == null ? null : batch.getInstitute().getId();
    }

    private Long instituteId(CourseContent content) {
        return content == null || content.getInstitute() == null ? null : content.getInstitute().getId();
    }

    private Long instituteId(LiveClassSession session) {
        return session == null || session.getInstitute() == null ? null : session.getInstitute().getId();
    }

    private Long instituteId(Assessment assessment) {
        return assessment == null || assessment.getInstitute() == null ? null : assessment.getInstitute().getId();
    }

    private record EmailDispatch(
            String to,
            String subject,
            String body,
            String context
    ) {
    }
}
