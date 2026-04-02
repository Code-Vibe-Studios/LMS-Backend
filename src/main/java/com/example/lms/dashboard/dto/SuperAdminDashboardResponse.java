package com.example.lms.dashboard.dto;

public record SuperAdminDashboardResponse(
        long totalInstitutes,
        long activeInstitutes,
        long inactiveInstitutes,
        long totalInstituteAdmins
) {
}

