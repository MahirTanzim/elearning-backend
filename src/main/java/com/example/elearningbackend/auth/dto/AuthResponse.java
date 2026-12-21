package com.example.elearningbackend.auth.dto;

import com.example.elearningbackend.user.dto.UserResponse;

public record AuthResponse(
        String accessToken,
        String RefreshToken,
        String tokenType,
        long expiresIn,
        UserResponse user) {
}