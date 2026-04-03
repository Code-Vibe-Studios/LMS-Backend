package com.example.lms.academic.batch.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record AssignStudentsRequest(
        @NotEmpty(message = "Student ids are required")
        List<@NotNull(message = "Student id is required") Long> studentIds
) {
}
