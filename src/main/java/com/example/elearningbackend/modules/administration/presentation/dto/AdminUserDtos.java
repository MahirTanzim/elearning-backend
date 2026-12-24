package com.example.elearningbackend.modules.administration.presentation.dto;

import com.example.elearningbackend.modules.users.application.util.AvatarUrls;
import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.Role;
import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.User;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

public final class AdminUserDtos {

    private AdminUserDtos() {}

    public record UserRow(
        Long id, String email, String fullName, String status, boolean emailVerified,
        Set<String> roles, String authProvider, String avatarUrl, LocalDateTime createdAt
    ) {
        public static UserRow from(User u) {
            return new UserRow(u.getId(), u.getEmail(), u.getFullName(), u.getStatus(), u.isEmailVerified(),
                u.getRoles().stream().map(Role::getName).collect(Collectors.toSet()),
                u.getAuthProvider(), AvatarUrls.of(u), u.getCreatedAt());
        }
    }

    public record UserDetail(
        UserRow user,
        String statusReason,
        LocalDateTime statusChangedAt,
        String instructorStatus,        // null when the user never applied
        Long instructorProfileId,
        long enrollmentCount,
        long paidOrderCount,
        long courseCount,
        long reviewCount
    ) {}
}