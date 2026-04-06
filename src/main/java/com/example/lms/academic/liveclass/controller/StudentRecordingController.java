package com.example.lms.academic.liveclass.controller;

import com.example.lms.academic.liveclass.service.LiveClassRecordingService;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Student Live Class Recordings")
@Validated
@RestController
@RequestMapping("/api/v1/student/recordings")
public class StudentRecordingController {

    private final LiveClassRecordingService liveClassRecordingService;

    public StudentRecordingController(LiveClassRecordingService liveClassRecordingService) {
        this.liveClassRecordingService = liveClassRecordingService;
    }

    @Operation(summary = "List live class recordings visible to the authenticated student")
    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> listRecordings(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long courseId) {
        return ApiResponse.success(
                "Recordings fetched successfully",
                liveClassRecordingService.listStudentRecordings(authenticatedUser, batchId, courseId));
    }

    @Operation(summary = "Get live class recording detail")
    @GetMapping("/{recordingId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> getRecording(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long recordingId) {
        return ApiResponse.success(
                "Recording fetched successfully",
                liveClassRecordingService.getAuthorizedRecording(authenticatedUser, recordingId));
    }

    @Operation(summary = "Generate short-lived playback URL")
    @GetMapping("/{recordingId}/playback-url")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> getPlaybackUrl(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long recordingId) {
        return ApiResponse.success(
                "Playback URL generated successfully",
                liveClassRecordingService.generatePlaybackUrl(authenticatedUser, recordingId));
    }
}
