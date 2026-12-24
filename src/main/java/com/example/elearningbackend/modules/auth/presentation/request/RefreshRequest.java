package com.example.elearningbackend.modules.auth.presentation.request;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequest(@NotBlank String refreshToken) {
}