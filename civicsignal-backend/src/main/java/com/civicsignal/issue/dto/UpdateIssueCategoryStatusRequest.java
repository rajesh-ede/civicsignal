package com.civicsignal.issue.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Request payload to activate or deactivate an issue category.
 */
public record UpdateIssueCategoryStatusRequest(
        @NotNull(message = "Active status must not be null")
        Boolean active
) {
}
