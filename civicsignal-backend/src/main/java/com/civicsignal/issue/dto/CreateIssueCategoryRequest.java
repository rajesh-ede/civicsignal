package com.civicsignal.issue.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Request payload for creating a new civic issue category.
 */
public record CreateIssueCategoryRequest(
        @NotBlank(message = "Category name must not be blank")
        @Size(min = 2, max = 100, message = "Category name must be between 2 and 100 characters")
        String name,

        @NotBlank(message = "Category code must not be blank")
        @Size(min = 2, max = 40, message = "Category code must be between 2 and 40 characters")
        @Pattern(
                regexp = "^[A-Za-z][A-Za-z0-9_]*$",
                message = "Category code must start with a letter and contain only letters, digits, or underscores"
        )
        String code,

        @Size(max = 1000, message = "Category description must not exceed 1000 characters")
        String description,

        UUID defaultDepartmentId
) {
}
