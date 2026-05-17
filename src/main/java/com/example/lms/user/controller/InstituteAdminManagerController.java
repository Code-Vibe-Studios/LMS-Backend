package com.example.lms.user.controller;

import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.dto.CreateManagerRequest;
import com.example.lms.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Institute Admin Managers")
@RestController
@RequestMapping("/api/v1/institute-admin/managers")
public class InstituteAdminManagerController {

    private final UserService userService;

    public InstituteAdminManagerController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "Create manager")
    @PostMapping
    @PreAuthorize("hasRole('INSTITUTE_ADMIN')")
    public ResponseEntity<ApiResponse<?>> createManager(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateManagerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Manager created successfully",
                        userService.createManager(authenticatedUser.instituteId(), request)
                ));
    }
}
