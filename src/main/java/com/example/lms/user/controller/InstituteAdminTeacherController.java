package com.example.lms.user.controller;

import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.dto.CreateTeacherRequest;
import com.example.lms.user.dto.UpdateUserStatusRequest;
import com.example.lms.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Institute Admin Teachers")
@RestController
@RequestMapping("/api/v1/institute-admin/teachers")
public class InstituteAdminTeacherController {

    private final UserService userService;

    public InstituteAdminTeacherController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "Create teacher")
    @PostMapping
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<?>> createTeacher(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateTeacherRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Teacher created successfully",
                        userService.createTeacher(authenticatedUser.instituteId(), request)
                ));
    }

    @Operation(summary = "List teachers")
    @GetMapping
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> getTeachers(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return ApiResponse.success(
                "Teachers fetched successfully",
                userService.getTeachers(authenticatedUser.instituteId())
        );
    }

    @Operation(summary = "Update teacher status")
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> updateTeacherStatus(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserStatusRequest request) {
        return ApiResponse.success(
                "Teacher status updated successfully",
                userService.updateTeacherStatus(authenticatedUser.instituteId(), id, request)
        );
    }
}
