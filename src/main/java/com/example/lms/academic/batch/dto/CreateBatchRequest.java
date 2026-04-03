package com.example.lms.academic.batch.dto;

import com.example.lms.common.enums.Status;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CreateBatchRequest(
        @NotNull(message = "Course id is required")
        Long courseId,

        @NotBlank(message = "Batch name is required")
        @Size(max = 150, message = "Batch name must be at most 150 characters")
        String name,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        @NotNull(message = "End date is required")
        LocalDate endDate,

        @NotNull(message = "Status is required")
        Status status
) {
}
