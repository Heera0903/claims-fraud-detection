package com.fraud.detection.dto.auth;

public record LoginResponse(
        String token,
        String tokenType,
        Long expiresIn,
        Long userId,
        String username,
        String email,
        String role
) {
}
