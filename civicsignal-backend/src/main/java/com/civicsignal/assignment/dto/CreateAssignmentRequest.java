package com.civicsignal.assignment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Request payload for assigning a {@code CivicIssue} to a {@code FIELD_WORKER}.
 */
public record CreateAssignmentRequest(
        @NotNull(message = "Field worker ID must not be null")
        UUID fieldWorkerId,

        @Size(max = 2000, message = "Notes must not exceed 2000 characters")
        String notes
) {
}
