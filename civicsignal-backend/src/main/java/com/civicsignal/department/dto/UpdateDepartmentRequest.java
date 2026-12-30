package com.civicsignal.department.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Partial update payload for an existing active department.
 * Only non-null fields are updated.
 */
public record UpdateDepartmentRequest(
        @Size(min = 2, max = 100, message = "Department name must be between 2 and 100 characters")
        String name,

        @Size(min = 2, max = 30, message = "Department code must be between 2 and 30 characters")
        @Pattern(
                regexp = "^[A-Za-z][A-Za-z0-9_]*$",
                message = "Department code must start with a letter and contain only letters, digits, or underscores"
        )
        String code,

        @Size(max = 1000, message = "Department description must not exceed 1000 characters")
        String description
) {
}
