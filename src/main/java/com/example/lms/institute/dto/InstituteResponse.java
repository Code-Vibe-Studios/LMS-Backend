package com.example.lms.institute.dto;

import com.example.lms.common.enums.Status;
import java.time.Instant;

public record InstituteResponse(
        Long id,
        String name,
        String code,
        String email,
        String phone,
        String address,
        Status status,
        Instant createdAt,
        Instant updatedAt
) {
}

