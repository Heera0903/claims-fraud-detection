package com.fraud.detection.dto.user;

import com.fraud.detection.entity.User;

import java.time.Instant;

public record UserResponse(
        Long id,
        String username,
        String email,
        String role,
        boolean enabled,
        int loginCount,
        Instant lastLoginAt,
        Instant createdAt,
        Long managerId,
        String managerName
) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name(),
                user.isEnabled(),
                user.getLoginCount(),
                user.getLastLoginAt(),
                user.getCreatedAt(),
                user.getManagerId(),
                null
        );
    }

    public static UserResponse from(User user, String managerName) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name(),
                user.isEnabled(),
                user.getLoginCount(),
                user.getLastLoginAt(),
                user.getCreatedAt(),
                user.getManagerId(),
                managerName
        );
    }
}
