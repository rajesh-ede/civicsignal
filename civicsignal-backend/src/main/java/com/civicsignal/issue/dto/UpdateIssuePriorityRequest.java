package com.civicsignal.issue.dto;

import com.civicsignal.common.enums.IssuePriority;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload to update a civic issue's priority.
 */
public record UpdateIssuePriorityRequest(
        @NotNull(message = "Priority must not be null")
        IssuePriority priority
) {
}
