package com.example.lms.academic.batch.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record BatchStudentAssignmentRequest(
        @NotNull(message = "Student ids are required")
        List<@NotNull(message = "Student id is required") Long> studentIds
) {
}
