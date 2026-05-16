package com.example.lms.profile.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.enums.Status;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProfileResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        RoleType role,
        Status status,
        Long instituteId,
        String instituteName,
        Instant createdAt,
        Instant updatedAt
) {
}
