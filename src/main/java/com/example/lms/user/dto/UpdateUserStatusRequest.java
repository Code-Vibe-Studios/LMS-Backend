package com.example.lms.user.dto;

import com.example.lms.common.enums.Status;
import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(
        @NotNull(message = "Status is required")
        Status status
) {
}
