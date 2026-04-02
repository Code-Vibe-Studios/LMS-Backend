package com.example.lms.dashboard.dto;

import com.example.lms.institute.dto.InstituteSummaryResponse;
import com.example.lms.user.dto.UserResponse;

public record InstituteAdminDashboardResponse(
        UserResponse user,
        InstituteSummaryResponse institute,
        InstituteAdminSummaryResponse summary
) {
}

