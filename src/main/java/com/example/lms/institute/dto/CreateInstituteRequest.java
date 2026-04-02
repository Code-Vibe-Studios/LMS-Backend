package com.example.lms.institute.dto;

import com.example.lms.common.enums.Status;
import com.example.lms.common.util.ValidationPatterns;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateInstituteRequest(
        @NotBlank(message = "Institute name is required")
        @Size(max = 150, message = "Institute name must be at most 150 characters")
        String name,

        @NotBlank(message = "Institute code is required")
        @Size(max = 50, message = "Institute code must be at most 50 characters")
        String code,

        @NotBlank(message = "Institute email is required")
        @Email(message = "Institute email is invalid")
        @Size(max = 150, message = "Institute email must be at most 150 characters")
        String email,

        @NotBlank(message = "Institute phone is required")
        @Pattern(regexp = ValidationPatterns.PHONE, message = "Institute phone is invalid")
        String phone,

        @NotBlank(message = "Institute address is required")
        @Size(max = 500, message = "Institute address must be at most 500 characters")
        String address,

        @NotNull(message = "Institute status is required")
        Status status
) {
}

