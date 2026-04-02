package com.example.lms.institute.dto;

import com.example.lms.common.enums.Status;
import java.time.Instant;

public record InstituteListItemResponse(
        Long id,
        String name,
        String code,
        String email,
        String phone,
        Status status,
        Instant createdAt
) {
}

