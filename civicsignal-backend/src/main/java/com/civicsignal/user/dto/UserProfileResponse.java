package com.civicsignal.user.dto;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.user.User;

import java.time.Instant;
import java.util.UUID;

/**
 * Self-service profile representation for the currently authenticated user.
 * Never exposes password hashes or authentication secrets.
 */
public record UserProfileResponse(
        UUID id,
        String fullName,
        String email,
        String phoneNumber,
        UserRole role,
        AccountStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
