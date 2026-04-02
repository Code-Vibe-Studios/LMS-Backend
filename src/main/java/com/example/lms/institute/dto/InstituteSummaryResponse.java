package com.example.lms.institute.dto;

import com.example.lms.common.enums.Status;

public record InstituteSummaryResponse(
        Long id,
        String name,
        String code,
        String email,
        String phone,
        String address,
        Status status
) {
}

