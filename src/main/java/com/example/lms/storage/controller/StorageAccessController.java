package com.example.lms.storage.controller;

import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.storage.dto.StorageDownloadUrlRequest;
import com.example.lms.storage.dto.StorageUploadCompleteRequest;
import com.example.lms.storage.dto.StorageUploadUrlRequest;
import com.example.lms.storage.service.StorageAccessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Storage Access")
@RestController
@RequestMapping("/api/v1/storage")
@RequiredArgsConstructor
public class StorageAccessController {

    private final StorageAccessService storageAccessService;

    @Operation(summary = "Generate signed upload URL for an existing course content upload")
    @PostMapping("/upload-url")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> generateUploadUrl(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody StorageUploadUrlRequest request) {
        return ApiResponse.success(
                "Signed upload URL generated successfully",
                storageAccessService.generateCourseContentUploadUrl(authenticatedUser, request));
    }

    @Operation(summary = "Generate signed download URL for supported LMS resources")
    @PostMapping("/download-url")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<?> generateDownloadUrl(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody StorageDownloadUrlRequest request) {
        return ApiResponse.success(
                "Signed download URL generated successfully",
                storageAccessService.generateDownloadUrl(authenticatedUser, request));
    }

    @Operation(summary = "Complete upload by validating object metadata and persisting file metadata")
    @PostMapping("/upload-complete")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN','MANAGER','TEACHER')")
    public ApiResponse<?> completeUpload(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody StorageUploadCompleteRequest request) {
        return ApiResponse.success(
                "Upload completed successfully",
                storageAccessService.completeUpload(authenticatedUser, request));
    }
}
