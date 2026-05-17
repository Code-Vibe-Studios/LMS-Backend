package com.example.lms.dashboard.controller;

import com.example.lms.common.response.ApiResponse;
import com.example.lms.dashboard.service.DashboardService;
import com.example.lms.security.service.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Institute Admin Dashboard")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/institute-admin/dashboard")
public class InstituteAdminDashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "Fetch institute admin dashboard")
    @GetMapping
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> dashboard(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return ApiResponse.success(
                "Dashboard fetched successfully",
                dashboardService.getInstituteAdminDashboard(authenticatedUser.id())
        );
    }
}
