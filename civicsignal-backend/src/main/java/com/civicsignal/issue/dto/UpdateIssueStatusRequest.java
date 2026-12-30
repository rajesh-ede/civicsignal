package com.civicsignal.issue.dto;

import com.civicsignal.common.enums.CivicIssueStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for controlled lifecycle transitions on a {@code CivicIssue}.
 */
public record UpdateIssueStatusRequest(
        @NotNull(message = "Target status must not be null")
        CivicIssueStatus status,

        @Size(max = 500, message = "Reason must not exceed 500 characters")
        String reason
) {
}
