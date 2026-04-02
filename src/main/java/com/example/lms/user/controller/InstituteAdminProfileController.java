package com.example.lms.user.controller;

import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.dto.UpdateProfileRequest;
import com.example.lms.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Institute Admin Profile")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/institute-admin/profile")
public class InstituteAdminProfileController {

    private final UserService userService;

    @Operation(summary = "Get own profile")
    @GetMapping
    @PreAuthorize("hasRole('INSTITUTE_ADMIN')")
    public ApiResponse<?> getProfile(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return ApiResponse.success("Profile fetched successfully", userService.getCurrentUserResponse(authenticatedUser.id()));
    }

    @Operation(summary = "Update own profile")
    @PutMapping
    @PreAuthorize("hasRole('INSTITUTE_ADMIN')")
    public ApiResponse<?> updateProfile(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ApiResponse.success("Profile updated successfully", userService.updateProfile(authenticatedUser.id(), request));
    }
}

