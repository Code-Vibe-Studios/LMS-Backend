package com.example.lms.academic.batch.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record AssignTeachersRequest(
        @NotEmpty(message = "Teacher ids are required")
        List<@NotNull(message = "Teacher id is required") Long> teacherIds
) {
}
