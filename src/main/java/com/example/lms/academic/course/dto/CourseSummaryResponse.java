package com.example.lms.academic.course.dto;

import com.example.lms.common.enums.CourseStatus;

public record CourseSummaryResponse(
        Long id,
        String title,
        String category,
        CourseStatus status
) {
}
