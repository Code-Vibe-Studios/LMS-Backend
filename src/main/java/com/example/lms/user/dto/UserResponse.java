package com.example.lms.user.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.enums.Status;
import com.example.lms.institute.dto.InstituteSummaryResponse;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record UserResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        RoleType role,
        Status status,
        InstituteSummaryResponse institute
) {
}

