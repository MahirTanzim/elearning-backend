package com.example.elearningbackend.modules.auth.presentation.request;

import jakarta.validation.constraints.NotBlank;

public record TokenRequest(@NotBlank String token) {
}