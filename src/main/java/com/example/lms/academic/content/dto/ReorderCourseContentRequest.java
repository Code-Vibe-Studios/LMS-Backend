package com.example.lms.academic.content.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ReorderCourseContentRequest(
        @NotNull(message = "Batch id is required")
        Long batchId,

        @NotEmpty(message = "At least one content item is required")
        List<@Valid ReorderCourseContentItemRequest> items
) {
}
