package com.civicsignal.user.dto;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.user.User;

import java.time.Instant;
import java.util.UUID;

/**
 * Administrative representation of a user account.
 * Never exposes password hashes or authentication secrets.
 */
public record UserResponse(
        UUID id,
        String fullName,
        String email,
        String phoneNumber,
        UserRole role,
        AccountStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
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
