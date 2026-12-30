package com.civicsignal.assignment.dto;

import com.civicsignal.common.enums.AssignmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating an assignment's lifecycle status.
 */
public record AssignmentStatusUpdateRequest(
        @NotNull(message = "Target status must not be null")
        AssignmentStatus status,

        @Size(max = 2000, message = "Reason or notes must not exceed 2000 characters")
        String reason
) {
}
