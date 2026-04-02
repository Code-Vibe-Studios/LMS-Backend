package com.example.lms.dashboard.controller;

import com.example.lms.common.response.ApiResponse;
import com.example.lms.dashboard.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Super Admin Dashboard")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/super-admin/dashboard")
public class SuperAdminDashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "Fetch super admin dashboard summary")
    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<?> dashboard() {
        return ApiResponse.success("Dashboard fetched successfully", dashboardService.getSuperAdminDashboard());
    }
}

