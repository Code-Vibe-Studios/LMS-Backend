package com.example.lms.academic.content.controller;

import com.example.lms.academic.content.dto.CompleteUploadRequest;
import com.example.lms.academic.content.dto.ReorderCourseContentRequest;
import com.example.lms.academic.content.dto.UpdateCourseContentRequest;
import com.example.lms.academic.content.dto.UploadInitRequest;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import com.example.lms.academic.content.service.TeacherCourseContentService;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Teacher Course Content")
@Validated
@RestController
@RequestMapping("/api/v1/teacher/content")
public class TeacherCourseContentController {

    private final TeacherCourseContentService teacherCourseContentService;

    public TeacherCourseContentController(TeacherCourseContentService teacherCourseContentService) {
        this.teacherCourseContentService = teacherCourseContentService;
    }

    @Operation(summary = "Initialize direct upload for course content")
    @PostMapping("/upload-init")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<?>> initializeUpload(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody UploadInitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Upload initialized successfully",
                        teacherCourseContentService.initializeUpload(authenticatedUser, request)
                ));
    }

    @Operation(summary = "Complete direct upload for course content")
    @PostMapping("/{id}/complete-upload")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> completeUpload(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id,
            @Valid @RequestBody CompleteUploadRequest request) {
        return ApiResponse.success(
                "Upload completed successfully",
                teacherCourseContentService.completeUpload(authenticatedUser, id, request)
        );
    }

    @Operation(summary = "List course content for assigned batches")
    @GetMapping
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> getContents(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) CourseContentStatus status,
            @RequestParam(required = false) CourseContentType contentType,
            @RequestParam(required = false) Long uploadedBy,
            @RequestParam(required = false) String title,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.success(
                "Content fetched successfully",
                teacherCourseContentService.getContents(
                        authenticatedUser,
                        batchId,
                        courseId,
                        status,
                        contentType,
                        uploadedBy,
                        title,
                        page,
                        size
                )
        );
    }

    @Operation(summary = "Get content details")
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> getContent(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        return ApiResponse.success(
                "Content fetched successfully",
                teacherCourseContentService.getContent(authenticatedUser, id)
        );
    }

    @Operation(summary = "Update content metadata")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> updateContent(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id,
            @Valid @RequestBody UpdateCourseContentRequest request) {
        return ApiResponse.success(
                "Content updated successfully",
                teacherCourseContentService.updateContent(authenticatedUser, id, request)
        );
    }

    @Operation(summary = "Soft delete content")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> deleteContent(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        return ApiResponse.success(
                "Content deleted successfully",
                java.util.Map.of("id", teacherCourseContentService.deleteContent(authenticatedUser, id))
        );
    }

    @Operation(summary = "Publish content")
    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> publishContent(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        return ApiResponse.success(
                "Content published successfully",
                teacherCourseContentService.updateStatus(authenticatedUser, id, CourseContentStatus.PUBLISHED)
        );
    }

    @Operation(summary = "Unpublish content")
    @PatchMapping("/{id}/unpublish")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> unpublishContent(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        return ApiResponse.success(
                "Content unpublished successfully",
                teacherCourseContentService.updateStatus(authenticatedUser, id, CourseContentStatus.DRAFT)
        );
    }

    @Operation(summary = "Archive content")
    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> archiveContent(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        return ApiResponse.success(
                "Content archived successfully",
                teacherCourseContentService.updateStatus(authenticatedUser, id, CourseContentStatus.ARCHIVED)
        );
    }

    @Operation(summary = "Reorder content within a batch")
    @PatchMapping("/reorder")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> reorderContent(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody ReorderCourseContentRequest request) {
        return ApiResponse.success(
                "Content reordered successfully",
                teacherCourseContentService.reorderContent(authenticatedUser, request)
        );
    }
}
