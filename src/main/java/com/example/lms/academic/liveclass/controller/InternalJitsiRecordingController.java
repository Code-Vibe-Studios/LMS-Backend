package com.example.lms.academic.liveclass.controller;

import com.example.lms.academic.liveclass.dto.RecordingFinalizedRequest;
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

    private final InternalJitsiRequestValidator internalJitsiRequestValidator;
    private final LiveClassRecordingService liveClassRecordingService;

    public InternalJitsiRecordingController(
            InternalJitsiRequestValidator internalJitsiRequestValidator,
            LiveClassRecordingService liveClassRecordingService) {
        this.internalJitsiRequestValidator = internalJitsiRequestValidator;
        this.liveClassRecordingService = liveClassRecordingService;
    }

    @PostMapping("/finalized")
    public ApiResponse<?> finalizeRecording(
            @RequestHeader(InternalJitsiRequestValidator.SHARED_SECRET_HEADER) String sharedSecret,
            @Valid @RequestBody RecordingFinalizedRequest request) {
        internalJitsiRequestValidator.validateSharedSecret(sharedSecret);
        return ApiResponse.success(
                "Recording finalized successfully",
                liveClassRecordingService.finalizeRecording(request));
    }
}
