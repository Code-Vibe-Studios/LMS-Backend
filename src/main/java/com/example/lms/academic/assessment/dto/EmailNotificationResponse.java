package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.EmailNotificationStatus;
import com.example.lms.academic.assessment.enums.EmailNotificationType;
import java.time.Instant;

public record EmailNotificationResponse(
        Long id,
        Long assessmentId,
        Long attemptId,
        Long recipientUserId,
        String recipientEmail,
        EmailNotificationType notificationType,
        EmailNotificationStatus status,
        String subject,
        String errorMessage,
        Instant queuedAt,
        Instant sentAt
) {
}
