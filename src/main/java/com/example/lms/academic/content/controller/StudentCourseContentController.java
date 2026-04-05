package com.example.lms.academic.content.controller;

import com.example.lms.academic.content.dto.UpdateProgressRequest;
import com.example.lms.academic.content.service.StudentCourseContentService;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Student Course Content")
@Validated
@RestController
@RequestMapping("/api/v1/student/content")
public class StudentCourseContentController {

    private final StudentCourseContentService studentCourseContentService;

    public StudentCourseContentController(StudentCourseContentService studentCourseContentService) {
        this.studentCourseContentService = studentCourseContentService;
    }

    @Operation(summary = "List published content for the authenticated student")
    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> getContents(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) String title,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.success(
                "Content fetched successfully",
                studentCourseContentService.getContents(authenticatedUser, batchId, courseId, title, page, size)
        );
    }

    @Operation(summary = "Get published content details for the authenticated student")
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> getContent(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        return ApiResponse.success(
                "Content fetched successfully",
                studentCourseContentService.getContent(authenticatedUser, id)
        );
    }

    @Operation(summary = "Generate a temporary private access URL for course content")
    @GetMapping("/{id}/access-url")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> getAccessUrl(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        return ApiResponse.success(
                "Access URL generated successfully",
                studentCourseContentService.generateAccessUrl(authenticatedUser, id)
        );
    }

    @Operation(summary = "Update student progress for content")
    @PostMapping("/{id}/progress")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> updateProgress(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id,
            @Valid @RequestBody UpdateProgressRequest request) {
        return ApiResponse.success(
                "Progress updated successfully",
                studentCourseContentService.updateProgress(authenticatedUser, id, request)
        );
    }
}
