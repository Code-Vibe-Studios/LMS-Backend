package com.example.lms.academic.liveclass.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record CreateLiveClassRequest(
        @NotNull(message = "Course id is required")
        Long courseId,

        @NotNull(message = "Batch id is required")
        Long batchId,

        @NotNull(message = "Host teacher id is required")
        Long hostTeacherId,

        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @Size(max = 5000, message = "Description must be at most 5000 characters")
        String description,

        @NotNull(message = "Scheduled start time is required")
        Instant scheduledStartAt,

        @NotNull(message = "Scheduled end time is required")
        Instant scheduledEndAt,

        Boolean autoRecordEnabled,

        Boolean attendanceRequired
) {

    @AssertTrue(message = "Scheduled end time must be after scheduled start time")
    public boolean isScheduleWindowValid() {
        return scheduledStartAt != null && scheduledEndAt != null && scheduledEndAt.isAfter(scheduledStartAt);
    }
}
