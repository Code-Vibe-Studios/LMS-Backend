package com.example.lms.academic.course.controller;

import com.example.lms.academic.course.dto.CreateCourseRequest;
import com.example.lms.academic.course.dto.UpdateCourseRequest;
import com.example.lms.academic.course.service.CourseService;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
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

@Tag(name = "Institute Admin Courses")
@RestController
@RequestMapping("/api/v1/institute-admin/courses")
public class InstituteAdminCourseController {

    private final CourseService courseService;

    public InstituteAdminCourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @Operation(summary = "Create course")
    @PostMapping
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<?>> createCourse(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateCourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Course created successfully",
                        courseService.createCourse(authenticatedUser.instituteId(), request)
                ));
    }

    @Operation(summary = "List courses")
    @GetMapping
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> getCourses(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return ApiResponse.success(
                "Courses fetched successfully",
                courseService.getCourses(authenticatedUser.instituteId())
        );
    }

    @Operation(summary = "Update course")
    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> updateCourse(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id,
            @Valid @RequestBody UpdateCourseRequest request) {
        return ApiResponse.success(
                "Course updated successfully",
                courseService.updateCourse(authenticatedUser.instituteId(), id, request)
        );
    }
}
