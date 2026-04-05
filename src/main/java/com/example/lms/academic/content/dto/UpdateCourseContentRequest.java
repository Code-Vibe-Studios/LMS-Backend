package com.example.lms.academic.content.dto;

import com.example.lms.academic.content.enums.CourseContentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UpdateCourseContentRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @Size(max = 5000, message = "Description must be at most 5000 characters")
        String description,

        @PositiveOrZero(message = "Duration seconds must be zero or greater")
        Long durationSeconds,

        @Size(max = 1000, message = "Thumbnail URL must be at most 1000 characters")
        String thumbnailUrl,

        @Size(max = 1000, message = "External URL must be at most 1000 characters")
        String externalUrl,

        @NotNull(message = "Order index is required")
        @PositiveOrZero(message = "Order index must be zero or greater")
        Integer orderIndex,

        @NotNull(message = "Status is required")
        CourseContentStatus status
) {
}
