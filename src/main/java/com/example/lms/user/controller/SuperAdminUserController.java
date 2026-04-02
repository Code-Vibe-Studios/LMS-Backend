package com.example.lms.user.controller;

import com.example.lms.common.response.ApiResponse;
import com.example.lms.user.dto.CreateInstituteAdminRequest;
import com.example.lms.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Super Admin Users")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/super-admin")
public class SuperAdminUserController {

    private final UserService userService;

    @Operation(summary = "Create institute admin")
    @PostMapping("/institute-admins")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<?>> createInstituteAdmin(@Valid @RequestBody CreateInstituteAdminRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Institute admin created successfully", userService.createInstituteAdmin(request)));
    }
}

