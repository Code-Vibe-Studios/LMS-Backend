package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.EmailNotificationType;
import jakarta.validation.constraints.Size;

public record EmailNotificationRequest(
        EmailNotificationType notificationType,
        Boolean notifyOnlyPendingStudents,
        @Size(max = 3000, message = "Custom email message must not exceed 3000 characters")
        String customEmailMessage
) {
}
