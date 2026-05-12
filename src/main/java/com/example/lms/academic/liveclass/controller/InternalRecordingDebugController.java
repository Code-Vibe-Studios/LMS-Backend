package com.example.lms.academic.liveclass.controller;

import com.example.lms.academic.liveclass.service.LiveClassRecordingService;
import com.example.lms.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Hidden
@RestController
@RequestMapping("/api/v1/internal/debug/recordings")
public class InternalRecordingDebugController {

    private final LiveClassRecordingService liveClassRecordingService;

    public InternalRecordingDebugController(LiveClassRecordingService liveClassRecordingService) {
        this.liveClassRecordingService = liveClassRecordingService;
    }

    @GetMapping("/{sessionId}")
    public ApiResponse<?> getRecordingDebug(@PathVariable String sessionId) {
        return ApiResponse.success(
                "Recording debug mapping fetched successfully",
                liveClassRecordingService.getRecordingDebug(sessionId));
    }
}
