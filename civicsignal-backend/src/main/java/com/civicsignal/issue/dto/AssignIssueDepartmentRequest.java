package com.civicsignal.issue.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Request payload to assign or re-route a {@code CivicIssue} to a municipal department.
 */
public record AssignIssueDepartmentRequest(
        @NotNull(message = "Department ID must not be null")
        UUID departmentId
) {
}
