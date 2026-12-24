package com.example.elearningbackend.modules.users.presentation.controller;

import com.example.elearningbackend.modules.users.application.service.UserAccountService;
import com.example.elearningbackend.modules.users.presentation.response.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class MeController {

    private final UserAccountService userAccounts;

    @GetMapping("/api/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return userAccounts.findById(userId);
    }
}