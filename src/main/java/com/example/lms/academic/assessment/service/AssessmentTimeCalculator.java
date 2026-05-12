package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class AssessmentTimeCalculator {

    public Instant calculateDueAt(Assessment assessment, AssessmentAttempt attempt) {
        Instant durationDueAt = attempt.getStartedAt().plus(Duration.ofMinutes(assessment.getDurationMinutes()));
        if (assessment.isAllowLateSubmission()) {
            return durationDueAt;
        }
        return durationDueAt.isAfter(assessment.getEndAt()) ? assessment.getEndAt() : durationDueAt;
    }

    public boolean isExpired(Assessment assessment, AssessmentAttempt attempt, Instant now) {
        return !now.isBefore(calculateDueAt(assessment, attempt));
    }

    public long remainingSeconds(Assessment assessment, AssessmentAttempt attempt, Instant now) {
        Instant dueAt = calculateDueAt(assessment, attempt);
        if (!now.isBefore(dueAt)) {
            return 0L;
        }
        return Duration.between(now, dueAt).getSeconds();
    }
}
