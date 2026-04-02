package com.example.lms.auth.dto;

import com.example.lms.user.dto.UserResponse;

public record LoginResponse(
        String accessToken,
        String tokenType,
        UserResponse user
) {
}

