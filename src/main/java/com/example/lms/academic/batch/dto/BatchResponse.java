package com.example.lms.academic.batch.dto;

import com.example.lms.academic.course.dto.CourseSummaryResponse;
import com.example.lms.common.enums.Status;
import java.time.Instant;
import java.time.LocalDate;

public record BatchResponse(
        Long id,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        Status status,
        CourseSummaryResponse course,
        long assignedTeachersCount,
        long assignedStudentsCount,
        Instant createdAt,
        Instant updatedAt
) {
}
