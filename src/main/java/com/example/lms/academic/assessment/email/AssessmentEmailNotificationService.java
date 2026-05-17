package com.example.lms.academic.assessment.email;

import com.example.lms.academic.assessment.dto.EmailNotificationResponse;
import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.entity.AssessmentEmailNotification;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import com.example.lms.academic.assessment.enums.EmailNotificationStatus;
import com.example.lms.academic.assessment.enums.EmailNotificationType;
import com.example.lms.academic.assessment.mapper.AssessmentEmailNotificationMapper;
import com.example.lms.academic.assessment.repository.AssessmentEmailNotificationRepository;
import com.example.lms.notification.email.EmailContent;
import com.example.lms.notification.email.EmailService;
import com.example.lms.user.entity.User;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

@Service
@Slf4j
@RequiredArgsConstructor
public class AssessmentEmailNotificationService {

    private final AssessmentEmailNotificationRepository notificationRepository;
    private final EmailService emailService;
    private final AssessmentEmailTemplateService templateService;
    private final AssessmentEmailNotificationMapper notificationMapper;

    @Value("${app.assessment-result-email-enabled:true}")
    private boolean assessmentResultEmailEnabled;

    public AssessmentEmailDispatchSummary notifyAssessmentPublished(
            Assessment assessment,
            List<User> students,
            String customMessage) {
        return queueNotifications(
                assessment,
                null,
                students,
                EmailNotificationType.ASSESSMENT_PUBLISHED,
                templateService.assessmentPublished(assessment, customMessage),
                true);
    }

    public AssessmentEmailDispatchSummary notifyAssessmentScheduleUpdated(
            Assessment assessment,
            List<User> students,
            Instant oldStartAt,
            Instant oldEndAt,
            Integer oldDurationMinutes,
            String customMessage) {
        return queueNotifications(
                assessment,
                null,
                students,
                EmailNotificationType.ASSESSMENT_SCHEDULE_UPDATED,
                templateService.assessmentScheduleUpdated(
                        assessment,
                        oldStartAt,
                        oldEndAt,
                        oldDurationMinutes,
                        customMessage),
                true);
    }

    public AssessmentEmailDispatchSummary notifyAssessmentClosed(
            Assessment assessment,
            List<User> students,
            String customMessage) {
        return queueNotifications(
                assessment,
                null,
                students,
                EmailNotificationType.ASSESSMENT_CLOSED,
                templateService.assessmentClosed(assessment, customMessage),
                true);
    }

    public AssessmentEmailDispatchSummary notifyManualEvaluationPending(
            Assessment assessment,
            AssessmentAttempt attempt,
            List<User> teachers) {
        return queueNotifications(
                assessment,
                attempt,
                teachers,
                EmailNotificationType.MANUAL_EVALUATION_PENDING,
                templateService.manualEvaluationPending(assessment, attempt),
                true);
    }

    public AssessmentEmailDispatchSummary notifyResultPublished(
            AssessmentResult result,
            String customMessage,
            boolean notifyStudent) {
        if (!notifyStudent || !assessmentResultEmailEnabled || result == null || result.getStudent() == null) {
            return new AssessmentEmailDispatchSummary(0, 0, 0);
        }
        return queueNotifications(
                result.getAssessment(),
                result.getAttempt(),
                List.of(result.getStudent()),
                EmailNotificationType.RESULT_PUBLISHED,
                templateService.resultPublished(result, customMessage),
                true);
    }

    public AssessmentEmailDispatchSummary notifyBulkResultsPublished(
            Assessment assessment,
            List<AssessmentResult> results,
            String customMessage,
            boolean notifyStudents) {
        if (!notifyStudents || !assessmentResultEmailEnabled || results == null || results.isEmpty()) {
            return new AssessmentEmailDispatchSummary(0, 0, 0);
        }
        int queued = 0;
        int skipped = 0;
        int failed = 0;
        for (AssessmentResult result : results) {
            AssessmentEmailDispatchSummary summary = notifyResultPublished(result, customMessage, true);
            queued += summary.queuedCount();
            skipped += summary.skippedCount();
            failed += summary.failedCount();
        }
        return new AssessmentEmailDispatchSummary(queued, skipped, failed);
    }

    public AssessmentEmailDispatchSummary notifyReminder(
            Assessment assessment,
            List<User> students,
            boolean beforeStart,
            String customMessage,
            boolean idempotent) {
        return queueNotifications(
                assessment,
                null,
                students,
                EmailNotificationType.ASSESSMENT_REMINDER,
                templateService.reminder(assessment, beforeStart, customMessage),
                idempotent);
    }

    public List<EmailNotificationResponse> getNotificationsForAssessment(Long assessmentId) {
        return notificationRepository.findAllByAssessment_IdOrderByQueuedAtDescIdDesc(assessmentId).stream()
                .map(notificationMapper::toResponse)
                .toList();
    }

    public boolean hasDeliveredReminderSince(Long assessmentId, Instant fromTime) {
        return notificationRepository.findAssessmentIdsWithNotificationSince(
                        EmailNotificationType.ASSESSMENT_REMINDER,
                        EmailNotificationStatus.SENT,
                        fromTime)
                .contains(assessmentId);
    }

    private AssessmentEmailDispatchSummary queueNotifications(
            Assessment assessment,
            AssessmentAttempt attempt,
            List<User> recipients,
            EmailNotificationType notificationType,
            EmailContent emailContent,
            boolean idempotent) {
        if (assessment == null || recipients == null || recipients.isEmpty()) {
            return new AssessmentEmailDispatchSummary(0, 0, 0);
        }

        Long expectedInstituteId = assessment.getInstitute() == null ? null : assessment.getInstitute().getId();
        Instant queuedAt = Instant.now();
        Map<String, User> uniqueRecipientByEmail = new LinkedHashMap<>();
        for (User recipient : recipients) {
            if (recipient == null || !StringUtils.hasText(recipient.getEmail())) {
                continue;
            }
            uniqueRecipientByEmail.putIfAbsent(recipient.getEmail().trim().toLowerCase(), recipient);
        }

        List<AssessmentEmailNotification> notifications = new ArrayList<>();
        int queued = 0;
        int skipped = 0;
        int failed = 0;
        Set<EmailNotificationStatus> duplicateStatuses = Set.of(EmailNotificationStatus.QUEUED, EmailNotificationStatus.SENT);

        for (User recipient : uniqueRecipientByEmail.values()) {
            AssessmentEmailNotification notification = AssessmentEmailNotification.builder()
                    .assessment(assessment)
                    .attempt(attempt)
                    .recipientUser(recipient)
                    .recipientEmail(recipient.getEmail().trim())
                    .notificationType(notificationType)
                    .subject(emailContent == null ? null : emailContent.subject())
                    .queuedAt(queuedAt)
                    .build();

            if (!StringUtils.hasText(notification.getRecipientEmail())) {
                notification.setStatus(EmailNotificationStatus.SKIPPED);
                notification.setErrorMessage("Recipient email is missing");
                notifications.add(notification);
                skipped++;
                continue;
            }
            if (expectedInstituteId != null
                    && (recipient.getInstitute() == null || !Objects.equals(recipient.getInstitute().getId(), expectedInstituteId))) {
                notification.setStatus(EmailNotificationStatus.SKIPPED);
                notification.setErrorMessage("Recipient belongs to a different institute");
                notifications.add(notification);
                skipped++;
                continue;
            }
            if (emailContent == null || !StringUtils.hasText(emailContent.subject())) {
                notification.setStatus(EmailNotificationStatus.SKIPPED);
                notification.setErrorMessage("Email subject is missing");
                notifications.add(notification);
                skipped++;
                continue;
            }
            if (idempotent && notificationRepository.existsByRecipientAndTypeAndStatus(
                    assessment.getId(),
                    attempt == null ? null : attempt.getId(),
                    recipient.getId(),
                    notificationType,
                    duplicateStatuses)) {
                notification.setStatus(EmailNotificationStatus.SKIPPED);
                notification.setErrorMessage("Duplicate notification skipped");
                notifications.add(notification);
                skipped++;
                continue;
            }

            notification.setStatus(EmailNotificationStatus.QUEUED);
            notifications.add(notification);
            queued++;
        }

        List<AssessmentEmailNotification> savedNotifications;
        try {
            savedNotifications = notificationRepository.saveAll(notifications);
        } catch (Exception exception) {
            log.error("Failed to queue assessment email notifications assessmentId={} type={}",
                    assessment.getId(),
                    notificationType,
                    exception);
            return new AssessmentEmailDispatchSummary(0, skipped, Math.max(uniqueRecipientByEmail.size() - skipped, 1));
        }

        List<Long> queuedIds = savedNotifications.stream()
                .filter(notification -> notification.getStatus() == EmailNotificationStatus.QUEUED)
                .map(AssessmentEmailNotification::getId)
                .toList();

        scheduleDispatch(queuedIds, emailContent == null ? null : emailContent.body());
        return new AssessmentEmailDispatchSummary(queued, skipped, failed);
    }

    private void scheduleDispatch(List<Long> notificationIds, String body) {
        if (notificationIds == null || notificationIds.isEmpty()) {
            return;
        }

        Runnable dispatchTask = () -> sendQueuedNotifications(notificationIds, body);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    dispatchTask.run();
                }
            });
        } else {
            dispatchTask.run();
        }
    }

    private void sendQueuedNotifications(Collection<Long> notificationIds, String body) {
        if (notificationIds == null || notificationIds.isEmpty()) {
            return;
        }

        List<AssessmentEmailNotification> notifications = notificationRepository.findAllByIdIn(notificationIds);
        Instant sentAt = Instant.now();
        for (AssessmentEmailNotification notification : notifications) {
            if (notification.getStatus() != EmailNotificationStatus.QUEUED) {
                continue;
            }
            boolean sent = emailService.sendEmailSafely(
                    notification.getRecipientEmail(),
                    notification.getSubject(),
                    body);
            if (sent) {
                notification.setStatus(EmailNotificationStatus.SENT);
                notification.setSentAt(sentAt);
                notification.setErrorMessage(null);
            } else {
                notification.setStatus(EmailNotificationStatus.FAILED);
                notification.setErrorMessage("Failed to send email");
            }
        }
        notificationRepository.saveAll(notifications);
    }

}
