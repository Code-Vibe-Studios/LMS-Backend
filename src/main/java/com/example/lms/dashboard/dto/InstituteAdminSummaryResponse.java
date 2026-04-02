package com.example.lms.dashboard.dto;

public record InstituteAdminSummaryResponse(
        long teachersCount,
        long studentsCount,
        long coursesCount,
        long batchesCount
) {
}

