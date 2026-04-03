package com.example.lms.academic.course.dto;

import com.example.lms.common.enums.CourseStatus;
import jakarta.validation.constraints.Size;

public record UpdateCourseRequest(
        @Size(max = 150, message = "Title must be at most 150 characters")
        String title,
        String description,
        @Size(max = 100, message = "Category must be at most 100 characters")
        String category,
        @Size(max = 500, message = "Thumbnail URL must be at most 500 characters")
        String thumbnailUrl,
        CourseStatus status
) {
}
