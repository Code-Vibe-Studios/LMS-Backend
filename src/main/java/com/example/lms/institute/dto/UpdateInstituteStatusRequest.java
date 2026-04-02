package com.example.lms.institute.dto;

import com.example.lms.common.enums.Status;
import jakarta.validation.constraints.NotNull;

public record UpdateInstituteStatusRequest(
        @NotNull(message = "Status is required")
        Status status
) {
}

