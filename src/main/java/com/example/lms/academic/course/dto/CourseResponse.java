package com.example.lms.academic.course.dto;

import com.example.lms.common.enums.CourseStatus;
import java.time.Instant;

public record CourseResponse(
        Long id,
        String title,
        String description,
        String category,
        String thumbnailUrl,
        CourseStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
