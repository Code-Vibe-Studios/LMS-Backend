package com.example.lms.academic.liveclass.controller;

import com.example.lms.academic.liveclass.dto.RecordingFinalizedRequest;
import com.example.lms.academic.liveclass.dto.RecordingResponse;
import com.example.lms.academic.liveclass.dto.RecordingStatusUpdateRequest;
import com.example.lms.academic.liveclass.dto.RecordingStatusUpdateResponse;
import com.example.lms.academic.liveclass.dto.RecordingUploadInitRequest;
import com.example.lms.academic.liveclass.dto.RecordingUploadInitResponse;
import com.example.lms.academic.liveclass.service.InternalJitsiRequestValidator;
import com.example.lms.academic.liveclass.service.LiveClassRecordingService;
import com.example.lms.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Hidden
@RestController
@RequestMapping("/api/v1/internal/jitsi/recordings")
public class InternalJitsiRecordingController {

    public static final String STATUS_CALLBACK_PATH = "/api/v1/internal/jitsi/recordings/status";
    public static final String FINALIZE_CALLBACK_PATH = "/api/v1/internal/jitsi/recordings/finalized";

    private final InternalJitsiRequestValidator internalJitsiRequestValidator;
    private final LiveClassRecordingService liveClassRecordingService;

    public InternalJitsiRecordingController(
            InternalJitsiRequestValidator internalJitsiRequestValidator,
            LiveClassRecordingService liveClassRecordingService) {
        this.internalJitsiRequestValidator = internalJitsiRequestValidator;
        this.liveClassRecordingService = liveClassRecordingService;
    }

    @PostMapping("/upload-init")
    public ApiResponse<RecordingUploadInitResponse> prepareRecordingUpload(
            @RequestHeader(InternalJitsiRequestValidator.SHARED_SECRET_HEADER) String sharedSecret,
            @Valid @RequestBody RecordingUploadInitRequest request) {
        internalJitsiRequestValidator.validateSharedSecret(sharedSecret);
        return ApiResponse.success(
                "Recording upload initialized successfully",
                liveClassRecordingService.prepareRecordingUpload(request));
    }

    @PostMapping("/status")
    public ApiResponse<RecordingStatusUpdateResponse> updateRecordingStatus(
            @RequestHeader(InternalJitsiRequestValidator.SHARED_SECRET_HEADER) String sharedSecret,
            @Valid @RequestBody RecordingStatusUpdateRequest request) {
        internalJitsiRequestValidator.validateSharedSecret(sharedSecret);
        return ApiResponse.success(
                "Recording status updated successfully",
                liveClassRecordingService.updateRecordingStatus(request));
    }

    @PostMapping("/finalized")
    public ApiResponse<RecordingResponse> finalizeRecording(
            @RequestHeader(InternalJitsiRequestValidator.SHARED_SECRET_HEADER) String sharedSecret,
            @Valid @RequestBody RecordingFinalizedRequest request) {
        internalJitsiRequestValidator.validateSharedSecret(sharedSecret);
        return ApiResponse.success(
                "Recording finalized successfully",
                liveClassRecordingService.finalizeRecording(request));
    }
}
