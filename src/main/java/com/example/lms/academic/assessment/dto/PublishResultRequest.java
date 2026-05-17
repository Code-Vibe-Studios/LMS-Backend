package com.example.lms.academic.assessment.dto;

import jakarta.validation.constraints.Size;

public record PublishResultRequest(
        Boolean notifyStudent,
        @Size(max = 3000, message = "Custom email message must not exceed 3000 characters")
        String customEmailMessage
) {
}
