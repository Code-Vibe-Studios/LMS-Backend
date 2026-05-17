package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentType;
import com.example.lms.academic.assessment.enums.ResultPublishMode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

public record UpdateAssessmentRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must not exceed 200 characters")
        String title,
        @Size(max = 5000, message = "Description must not exceed 5000 characters")
        String description,
        @Size(max = 10000, message = "Instructions must not exceed 10000 characters")
        String instructions,
        @NotNull(message = "Assessment type is required")
        AssessmentType type,
        @NotNull(message = "Course id is required")
        Long courseId,
        @NotNull(message = "Batch id is required")
        Long batchId,
        @NotNull(message = "Start time is required")
        Instant startAt,
        @NotNull(message = "End time is required")
        Instant endAt,
        @NotNull(message = "Duration is required")
        @Min(value = 1, message = "Duration must be at least 1 minute")
        Integer durationMinutes,
        @NotNull(message = "Total marks are required")
        @DecimalMin(value = "0.01", message = "Total marks must be greater than zero")
        BigDecimal totalMarks,
        @NotNull(message = "Pass marks are required")
        @DecimalMin(value = "0.00", message = "Pass marks must be zero or greater")
        BigDecimal passMarks,
        @NotNull(message = "Maximum attempts are required")
        @Min(value = 1, message = "Maximum attempts must be at least 1")
        Integer maxAttempts,
        Boolean allowLateSubmission,
        Boolean shuffleQuestions,
        Boolean shuffleOptions,
        @NotNull(message = "Result publish mode is required")
        ResultPublishMode resultPublishMode,
        Boolean notifyStudentsOnScheduleChange,
        @Size(max = 3000, message = "Schedule change email message must not exceed 3000 characters")
        String scheduleChangeEmailMessage
) {
}
