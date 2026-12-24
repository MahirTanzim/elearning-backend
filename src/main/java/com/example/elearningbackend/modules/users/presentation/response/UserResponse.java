package com.example.elearningbackend.modules.users.presentation.response;

import com.example.elearningbackend.modules.users.application.util.AvatarUrls;
import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.Role;
import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.User;
import java.util.Set;
import java.util.stream.Collectors;

public record UserResponse(
        Long id,
        String email,
        String fullName,
        String status,
        boolean emailVerified,
        Set<String> roles,
        String avatarUrl) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getStatus(),
                user.isEmailVerified(),
                user.getRoles().stream().map(Role::getName).collect(Collectors.toSet()),
                AvatarUrls.of(user)

        );
    }
}