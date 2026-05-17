package com.example.lms.academic.liveclass.controller;

import com.example.lms.academic.liveclass.dto.CreateLiveClassRequest;
import com.example.lms.academic.liveclass.dto.EndLiveClassRequest;
import com.example.lms.academic.liveclass.enums.LiveClassStatus;
import com.example.lms.academic.liveclass.service.LiveClassAttendanceService;
import com.example.lms.academic.liveclass.service.LiveClassSessionService;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

@Tag(name = "Institute Admin Live Classes")
@Validated
@RestController
@RequestMapping("/api/v1/institute-admin/live-classes")
public class InstituteAdminLiveClassController {

    private final LiveClassSessionService liveClassSessionService;
    private final LiveClassAttendanceService liveClassAttendanceService;

    public InstituteAdminLiveClassController(
            LiveClassSessionService liveClassSessionService,
            LiveClassAttendanceService liveClassAttendanceService) {
        this.liveClassSessionService = liveClassSessionService;
        this.liveClassAttendanceService = liveClassAttendanceService;
    }

    @Operation(summary = "Create and schedule a live class")
    @PostMapping
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<?>> createLiveClass(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateLiveClassRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Live class created successfully",
                        liveClassSessionService.createLiveClass(authenticatedUser, request)));
    }

    @Operation(summary = "List live classes for the authenticated institute admin")
    @GetMapping
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> listLiveClasses(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) LiveClassStatus status) {
        return ApiResponse.success(
                "Live classes fetched successfully",
                liveClassSessionService.listInstituteLiveClasses(authenticatedUser, batchId, courseId, status));
    }

    @Operation(summary = "Get live class detail")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> getLiveClass(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        return ApiResponse.success(
                "Live class fetched successfully",
                liveClassSessionService.getInstituteLiveClass(authenticatedUser, id));
    }

    @Operation(summary = "Cancel a scheduled live class")
    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> cancelLiveClass(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        return ApiResponse.success(
                "Live class cancelled successfully",
                liveClassSessionService.cancelSession(authenticatedUser, id));
    }

    @Operation(summary = "End a live class")
    @PatchMapping("/{id}/end")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> endLiveClass(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id,
            @RequestBody(required = false) @Valid EndLiveClassRequest request) {
        return ApiResponse.success(
                "Live class ended successfully",
                liveClassSessionService.endSession(authenticatedUser, id, request));
    }

    @Operation(summary = "Export attendance as Excel")
    @GetMapping("/{id}/attendance.xlsx")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ResponseEntity<ByteArrayResource> exportAttendance(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable Long id) {
        var export = liveClassAttendanceService.exportAttendanceExcel(authenticatedUser, id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + export.fileName() + "\"")
                .body(new ByteArrayResource(export.content()));
    }
}
