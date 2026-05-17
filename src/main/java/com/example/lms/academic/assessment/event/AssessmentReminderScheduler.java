package com.example.lms.academic.assessment.event;

import com.example.lms.academic.assessment.email.AssessmentEmailNotificationService;
import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.repository.AssessmentAttemptRepository;
import com.example.lms.academic.assessment.repository.AssessmentRepository;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.user.entity.User;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AssessmentReminderScheduler {

    private static final Set<AssessmentAttemptStatus> SUBMITTED_STATUSES = EnumSet.of(
            AssessmentAttemptStatus.SUBMITTED,
            AssessmentAttemptStatus.AUTO_SUBMITTED,
            AssessmentAttemptStatus.EVALUATED,
            AssessmentAttemptStatus.AUTO_EVALUATED,
            AssessmentAttemptStatus.MANUAL_EVALUATION_PENDING,
            AssessmentAttemptStatus.MANUALLY_EVALUATED,
            AssessmentAttemptStatus.RESULT_PUBLISHED
    );

    private final AssessmentRepository assessmentRepository;
    private final BatchStudentRepository batchStudentRepository;
    private final AssessmentAttemptRepository assessmentAttemptRepository;
    private final AssessmentEmailNotificationService emailNotificationService;

    @Value("${app.assessment-reminder-enabled:true}")
    private boolean reminderEnabled;

    @Value("${app.assessment-reminder-before-start-minutes:60}")
    private int beforeStartMinutes;

    @Value("${app.assessment-reminder-before-end-minutes:30}")
    private int beforeEndMinutes;

    @Scheduled(fixedDelayString = "${app.assessment-reminder-job-interval-ms:300000}")
    public void sendAssessmentReminders() {
        if (!reminderEnabled) {
            return;
        }

        Instant now = Instant.now();
        processBeforeStartReminders(now);
        processBeforeEndReminders(now);
    }

    private void processBeforeStartReminders(Instant now) {
        Instant toTime = now.plusSeconds(Math.max(beforeStartMinutes, 1) * 60L);
        List<Assessment> assessments = assessmentRepository.findPublishedStartingBetween(
                AssessmentStatus.PUBLISHED,
                now,
                toTime);
        for (Assessment assessment : assessments) {
            try {
                List<User> students = batchStudentRepository.findStudentsByBatchIdAndInstituteId(
                        assessment.getBatch().getId(),
                        assessment.getInstitute().getId());
                emailNotificationService.notifyReminder(assessment, students, true, null, true);
            } catch (Exception exception) {
                log.error("Failed to send pre-start reminder assessmentId={}", assessment.getId(), exception);
            }
        }
    }

    private void processBeforeEndReminders(Instant now) {
        Instant toTime = now.plusSeconds(Math.max(beforeEndMinutes, 1) * 60L);
        List<Assessment> assessments = assessmentRepository.findPublishedEndingBetween(
                AssessmentStatus.PUBLISHED,
                now,
                toTime);
        for (Assessment assessment : assessments) {
            try {
                List<User> students = batchStudentRepository.findStudentsByBatchIdAndInstituteId(
                        assessment.getBatch().getId(),
                        assessment.getInstitute().getId());
                List<Long> submittedStudentIds = assessmentAttemptRepository.findSubmittedStudentIdsByAssessmentId(
                        assessment.getId(),
                        SUBMITTED_STATUSES);
                Set<Long> submittedStudentIdSet = Set.copyOf(submittedStudentIds);
                List<User> pendingStudents = students.stream()
                        .filter(student -> !submittedStudentIdSet.contains(student.getId()))
                        .toList();
                emailNotificationService.notifyReminder(assessment, pendingStudents, false, null, true);
            } catch (Exception exception) {
                log.error("Failed to send pre-end reminder assessmentId={}", assessment.getId(), exception);
            }
        }
    }
}
