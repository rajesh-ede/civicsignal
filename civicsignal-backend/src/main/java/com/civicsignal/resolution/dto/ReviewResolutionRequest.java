package com.civicsignal.resolution.dto;

import jakarta.validation.constraints.Size;

/**
 * Optional request payload when a {@code DEPARTMENT_OFFICER} or {@code ADMIN}
 * approves or rejects a submitted resolution.
 */
public record ReviewResolutionRequest(
        @Size(max = 2000, message = "Review remarks must not exceed 2000 characters")
        String remarks
) {
}
