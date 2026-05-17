package com.example.lms.academic.batch.controller;

import com.example.lms.academic.batch.dto.BatchStudentAssignmentRequest;
import com.example.lms.academic.batch.dto.BatchTeacherAssignmentRequest;
import com.example.lms.academic.batch.service.BatchMembershipService;
import com.example.lms.academic.batch.service.BatchService;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.security.service.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Institute Admin Batch Membership")
@RestController
@RequestMapping("/api/v1/institute-admin/batches")
public class InstituteAdminBatchMembershipController {

    private final BatchMembershipService batchMembershipService;
    private final BatchService batchService;

    public InstituteAdminBatchMembershipController(
            BatchMembershipService batchMembershipService,
            BatchService batchService) {
        this.batchMembershipService = batchMembershipService;
        this.batchService = batchService;
    }

    @Operation(summary = "List assigned teachers for a batch")
    @GetMapping("/{batchId}/teachers")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> getBatchTeachers(
            @PathVariable Long batchId,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return ApiResponse.success(
                "Batch teachers fetched successfully",
                batchMembershipService.getBatchTeachers(batchId, authenticatedUser)
        );
    }

    @Operation(summary = "Add teachers to a batch")
    @PostMapping("/{batchId}/teachers")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> addTeachers(
            @PathVariable Long batchId,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody BatchTeacherAssignmentRequest request) {
        return ApiResponse.success(
                "Teachers assigned successfully",
                batchMembershipService.addTeachers(batchId, request, authenticatedUser)
        );
    }

    @Operation(summary = "Replace teachers for a batch")
    @PutMapping("/{batchId}/teachers")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> replaceTeachers(
            @PathVariable Long batchId,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody BatchTeacherAssignmentRequest request) {
        return ApiResponse.success(
                "Teacher membership replaced successfully",
                batchMembershipService.replaceTeachers(batchId, request, authenticatedUser)
        );
    }

    @Operation(summary = "Remove a teacher from a batch")
    @DeleteMapping("/{batchId}/teachers/{teacherId}")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> removeTeacher(
            @PathVariable Long batchId,
            @PathVariable Long teacherId,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return ApiResponse.success(
                "Teacher removed from batch successfully",
                batchMembershipService.removeTeacher(batchId, teacherId, authenticatedUser)
        );
    }

    @Operation(summary = "List assigned students for a batch")
    @GetMapping("/{batchId}/students")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> getBatchStudents(
            @PathVariable Long batchId,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return ApiResponse.success(
                "Batch students fetched successfully",
                batchMembershipService.getBatchStudents(batchId, authenticatedUser)
        );
    }

    @Operation(summary = "Add students to a batch")
    @PostMapping("/{batchId}/students")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> addStudents(
            @PathVariable Long batchId,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody BatchStudentAssignmentRequest request) {
        return ApiResponse.success(
                "Students assigned successfully",
                batchMembershipService.addStudents(batchId, request, authenticatedUser)
        );
    }

    @Operation(summary = "Replace students for a batch")
    @PutMapping("/{batchId}/students")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> replaceStudents(
            @PathVariable Long batchId,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody BatchStudentAssignmentRequest request) {
        return ApiResponse.success(
                "Student membership replaced successfully",
                batchMembershipService.replaceStudents(batchId, request, authenticatedUser)
        );
    }

    @Operation(summary = "Remove a student from a batch")
    @DeleteMapping("/{batchId}/students/{studentId}")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> removeStudent(
            @PathVariable Long batchId,
            @PathVariable Long studentId,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return ApiResponse.success(
                "Student removed from batch successfully",
                batchMembershipService.removeStudent(batchId, studentId, authenticatedUser)
        );
    }

    @Operation(summary = "Replace teachers for a batch (legacy compatibility endpoint)")
    @PostMapping("/{batchId}/assign-teachers")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> assignTeachers(
            @PathVariable Long batchId,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody BatchTeacherAssignmentRequest request) {
        batchMembershipService.replaceTeachers(batchId, request, authenticatedUser);
        return ApiResponse.success(
                "Teachers assigned successfully",
                batchService.getBatchResponse(authenticatedUser.instituteId(), batchId)
        );
    }

    @Operation(summary = "Replace students for a batch (legacy compatibility endpoint)")
    @PostMapping("/{batchId}/assign-students")
    @PreAuthorize("hasAnyRole('INSTITUTE_ADMIN', 'MANAGER')")
    public ApiResponse<?> assignStudents(
            @PathVariable Long batchId,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody BatchStudentAssignmentRequest request) {
        batchMembershipService.replaceStudents(batchId, request, authenticatedUser);
        return ApiResponse.success(
                "Students assigned successfully",
                batchService.getBatchResponse(authenticatedUser.instituteId(), batchId)
        );
    }
}
