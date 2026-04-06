package com.example.lms.academic.liveclass.dto;

import jakarta.validation.constraints.Size;

public record EndLiveClassRequest(
        @Size(max = 500, message = "Reason must be at most 500 characters")
        String reason
) {
}
