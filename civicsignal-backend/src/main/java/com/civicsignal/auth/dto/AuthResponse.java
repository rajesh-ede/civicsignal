package com.civicsignal.auth.dto;

import com.civicsignal.common.enums.UserRole;

import java.util.UUID;

/**
 * Response payload returned after successful registration or login.
 * Never exposes passwords or password hashes.
 */
public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UUID userId,
        String fullName,
        String email,
        UserRole role
) {
    public static final String BEARER_TOKEN_TYPE = "Bearer";

    public static AuthResponse bearer(
            String accessToken,
            long expiresIn,
            UUID userId,
            String fullName,
            String email,
            UserRole role
    ) {
        return new AuthResponse(
                accessToken,
                BEARER_TOKEN_TYPE,
                expiresIn,
                userId,
                fullName,
                email,
                role
        );
    }

    @Override
    public String toString() {
        return "AuthResponse{userId=" + userId + ", email='" + email + "', role=" + role + '}';
    }
}
