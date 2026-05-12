package com.example.lms.academic.liveclass.controller;

import com.example.lms.academic.liveclass.dto.EndLiveClassRequest;
import com.example.lms.academic.liveclass.dto.ParticipantEventRequest;
import com.example.lms.academic.liveclass.dto.RecordingEventRequest;
import com.example.lms.academic.liveclass.enums.LiveClassStatus;
import com.example.lms.academic.liveclass.service.LiveClassAttendanceService;
import com.example.lms.academic.liveclass.service.LiveClassSessionService;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Teacher Live Classes")
@Validated
@RestController
@RequestMapping("/api/v1/teacher/live-classes")
public class TeacherLiveClassController {

    private final LiveClassSessionService liveClassSessionService;
    private final LiveClassAttendanceService liveClassAttendanceService;

    public TeacherLiveClassController(
            LiveClassSessionService liveClassSessionService,
            LiveClassAttendanceService liveClassAttendanceService) {
        this.liveClassSessionService = liveClassSessionService;
        this.liveClassAttendanceService = liveClassAttendanceService;
    }

    @Operation(summary = "List live classes visible to the authenticated teacher")
    @GetMapping
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> listLiveClasses(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) LiveClassStatus status) {
        return ApiResponse.success(
                "Live classes fetched successfully",
                liveClassSessionService.listTeacherLiveClasses(authenticatedUser, batchId, courseId, status));
    }

    @Operation(summary = "Get live class detail")
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> getLiveClass(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        return ApiResponse.success(
                "Live class fetched successfully",
                liveClassSessionService.getTeacherLiveClass(authenticatedUser, id));
    }

    @Operation(summary = "Start a live class")
    @PostMapping("/{id}/start")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> startLiveClass(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        return ApiResponse.success(
                "Live class started successfully",
                liveClassSessionService.startSession(authenticatedUser, id));
    }

    @Operation(summary = "End a live class")
    @PatchMapping("/{id}/end")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> endLiveClass(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id,
            @RequestBody(required = false) @Valid EndLiveClassRequest request) {
        return ApiResponse.success(
                "Live class ended successfully",
                liveClassSessionService.endSession(authenticatedUser, id, request));
    }

    @Operation(summary = "Record a Jitsi/Jibri recording event from the teacher client")
    @PostMapping("/{id}/recording-events")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> recordRecordingEvent(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id,
            @Valid @RequestBody RecordingEventRequest request) {
        return ApiResponse.success(
                "Recording event recorded successfully",
                liveClassSessionService.recordTeacherRecordingEvent(authenticatedUser, id, request));
    }

    @Operation(summary = "Build Jitsi meeting payload for teacher")
    @GetMapping("/{id}/meeting-payload")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> getMeetingPayload(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        return ApiResponse.success(
                "Meeting payload generated successfully",
                liveClassSessionService.getTeacherMeetingPayload(authenticatedUser, id));
    }

    @Operation(summary = "Record a participant event from the teacher client")
    @PostMapping("/{id}/events")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<?> recordParticipantEvent(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id,
            @Valid @RequestBody ParticipantEventRequest request) {
        liveClassAttendanceService.recordParticipantEvent(authenticatedUser, id, request);
        return ApiResponse.success(
                "Participant event recorded successfully",
                Map.of("sessionId", id, "eventType", request.eventType().name()));
    }
}
