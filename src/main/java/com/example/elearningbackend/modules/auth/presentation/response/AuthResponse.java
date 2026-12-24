package com.example.elearningbackend.modules.auth.presentation.response;

import com.example.elearningbackend.modules.users.presentation.response.UserResponse;

public record AuthResponse(
        String accessToken,
        String RefreshToken,
        String tokenType,
        long expiresIn,
        UserResponse user) {
}