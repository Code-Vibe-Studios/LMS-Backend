package com.example.lms.academic.content.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ReorderCourseContentItemRequest(
        @NotNull(message = "Content id is required")
        Long contentId,

        @NotNull(message = "Order index is required")
        @PositiveOrZero(message = "Order index must be zero or greater")
        Integer orderIndex
) {
}
