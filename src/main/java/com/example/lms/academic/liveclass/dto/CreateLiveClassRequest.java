package com.example.lms.academic.liveclass.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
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
        @JsonAlias({"teacherId", "teacher_id", "host_teacher_id"})
        Long hostTeacherId,

        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @Size(max = 5000, message = "Description must be at most 5000 characters")
        String description,

        @NotNull(message = "Scheduled start time is required")
        @JsonAlias({"startTime", "startAt", "scheduledStartTime", "scheduled_start_at"})
        Instant scheduledStartAt,

        @NotNull(message = "Scheduled end time is required")
        @JsonAlias({"endTime", "endAt", "scheduledEndTime", "scheduled_end_at"})
        Instant scheduledEndAt,

        @JsonAlias({"autoRecordingEnabled", "autoRecording", "recordingEnabled", "auto_record_enabled"})
        Boolean autoRecordEnabled,

        Boolean attendanceRequired
) {

    @AssertTrue(message = "Scheduled end time must be after scheduled start time")
    public boolean isScheduleWindowValid() {
        return scheduledStartAt != null && scheduledEndAt != null && scheduledEndAt.isAfter(scheduledStartAt);
    }
}
