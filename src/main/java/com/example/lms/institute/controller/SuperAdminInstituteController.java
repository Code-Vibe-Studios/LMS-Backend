package com.example.lms.institute.controller;

import com.example.lms.common.enums.Status;
import com.example.lms.common.response.ApiResponse;
import com.example.lms.institute.dto.CreateInstituteRequest;
import com.example.lms.institute.dto.UpdateInstituteStatusRequest;
import com.example.lms.institute.service.InstituteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Super Admin Institutes")
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/super-admin/institutes")
public class SuperAdminInstituteController {

    private final InstituteService instituteService;

    @Operation(summary = "Create institute")
    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<?>> createInstitute(@Valid @RequestBody CreateInstituteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Institute created successfully", instituteService.createInstitute(request)));
    }

    @Operation(summary = "List institutes with pagination, search, and optional status filter")
    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<?> getInstitutes(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page must be zero or greater") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Size must be at least 1") @Max(value = 100, message = "Size must not exceed 100") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Status status
    ) {
        return ApiResponse.success(
                "Institutes fetched successfully",
                instituteService.getInstitutes(page, size, search, status)
        );
    }

    @Operation(summary = "Get institute details")
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<?> getInstitute(@PathVariable Long id) {
        return ApiResponse.success("Institute fetched successfully", instituteService.getInstitute(id));
    }

    @Operation(summary = "Update institute status")
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<?> updateInstituteStatus(@PathVariable Long id, @Valid @RequestBody UpdateInstituteStatusRequest request) {
        return ApiResponse.success("Institute status updated successfully", instituteService.updateStatus(id, request));
    }
}

