package com.example.lms.profile.controller;

import com.example.lms.common.response.ApiResponse;
import com.example.lms.profile.dto.ChangePasswordRequest;
import com.example.lms.profile.dto.ProfileResponse;
import com.example.lms.profile.dto.UpdateProfileRequest;
import com.example.lms.profile.service.ProfileService;
import com.example.lms.security.service.AuthenticatedUser;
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

@Tag(name = "Profile")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/profile")
public class ProfileController {

    private final ProfileService profileService;

    @Operation(summary = "Get own authenticated profile")
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ProfileResponse> getMyProfile(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return ApiResponse.success("Profile fetched successfully", profileService.getMyProfile(authenticatedUser));
    }

    @Operation(summary = "Update own profile name fields")
    @PutMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ProfileResponse> updateMyProfile(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ApiResponse.success("Profile updated successfully", profileService.updateMyProfile(authenticatedUser, request));
    }

    @Operation(summary = "Change own password")
    @PutMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<?> changePassword(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        profileService.changePassword(authenticatedUser, request);
        return ApiResponse.success("Password changed successfully", null);
    }
}
