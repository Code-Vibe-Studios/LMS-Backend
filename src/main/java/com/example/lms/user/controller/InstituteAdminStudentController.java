package com.example.lms.user.controller;

import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.dto.CreateStudentRequest;
import com.example.lms.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Institute Admin Students")
@RestController
@RequestMapping("/api/v1/institute-admin/students")
public class InstituteAdminStudentController {

    private final UserService userService;

    public InstituteAdminStudentController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "Create student")
    @PostMapping
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<?>> createStudent(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateStudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Student created successfully",
                        userService.createStudent(authenticatedUser.instituteId(), request)
                ));
    }

    @Operation(summary = "List students")
    @GetMapping
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> getStudents(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return ApiResponse.success(
                "Students fetched successfully",
                userService.getStudents(authenticatedUser.instituteId())
        );
    }
}
