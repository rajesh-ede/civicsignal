package com.civicsignal.department.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

/**
 * Request payload to assign an eligible staff user to a department.
 */
public record MembershipRequest(
        @NotNull(message = "User ID must not be null")
        UUID userId,

        boolean primary,

        Instant joinedAt
) {
}
