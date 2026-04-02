package com.example.lms.user.dto;

import com.example.lms.common.enums.Status;
import com.example.lms.common.util.ValidationPatterns;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateInstituteAdminRequest(
        @NotBlank(message = "First name is required")
        @Size(max = 100, message = "First name must be at most 100 characters")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100, message = "Last name must be at most 100 characters")
        String lastName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email is invalid")
        @Size(max = 150, message = "Email must be at most 150 characters")
        String email,

        @NotBlank(message = "Phone is required")
        @Pattern(regexp = ValidationPatterns.PHONE, message = "Phone is invalid")
        String phone,

        @NotBlank(message = "Password is required")
        @Pattern(
                regexp = ValidationPatterns.PASSWORD,
                message = "Password must be 8-64 characters and include uppercase, lowercase, number, and special character"
        )
        String password,

        @NotNull(message = "Institute id is required")
        Long instituteId,

        @NotNull(message = "Status is required")
        Status status
) {
}

