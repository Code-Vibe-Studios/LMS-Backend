package com.example.lms.academic.liveclass.controller;

import com.example.lms.academic.liveclass.enums.LiveClassStatus;
import com.example.lms.academic.liveclass.service.LiveClassAttendanceService;
import com.example.lms.academic.liveclass.service.LiveClassSessionService;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Student Live Classes")
@Validated
@RestController
@RequestMapping("/api/v1/student/live-classes")
public class StudentLiveClassController {

    private final LiveClassSessionService liveClassSessionService;
    private final LiveClassAttendanceService liveClassAttendanceService;

    public StudentLiveClassController(
            LiveClassSessionService liveClassSessionService,
            LiveClassAttendanceService liveClassAttendanceService) {
        this.liveClassSessionService = liveClassSessionService;
        this.liveClassAttendanceService = liveClassAttendanceService;
    }

    @Operation(summary = "List live classes visible to the authenticated student")
    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> listLiveClasses(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) LiveClassStatus status) {
        return ApiResponse.success(
                "Live classes fetched successfully",
                liveClassSessionService.listStudentLiveClasses(authenticatedUser, batchId, courseId, status));
    }

    @Operation(summary = "Get live class detail")
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> getLiveClass(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        return ApiResponse.success(
                "Live class fetched successfully",
                liveClassSessionService.getStudentLiveClass(authenticatedUser, id));
    }

    @Operation(summary = "Build Jitsi meeting payload for student")
    @GetMapping("/{id}/meeting-payload")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> getMeetingPayload(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        return ApiResponse.success(
                "Meeting payload generated successfully",
                liveClassSessionService.getStudentMeetingPayload(authenticatedUser, id));
    }

    @Operation(summary = "Record student join for attendance")
    @PostMapping("/{id}/join")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> joinLiveClass(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        liveClassAttendanceService.recordJoin(authenticatedUser, id);
        return ApiResponse.success("Join recorded successfully", Map.of("sessionId", id));
    }

    @Operation(summary = "Record student leave for attendance")
    @PostMapping("/{id}/leave")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<?> leaveLiveClass(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        liveClassAttendanceService.recordLeave(authenticatedUser, id);
        return ApiResponse.success("Leave recorded successfully", Map.of("sessionId", id));
    }
}
