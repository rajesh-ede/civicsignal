package com.civicsignal.issue.dto;

import com.civicsignal.common.enums.IssuePriority;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Authorized request payload for creating a new {@code CivicIssue}.
 */
public record CreateCivicIssueRequest(
        @NotBlank(message = "Issue code must not be blank")
        @Size(min = 3, max = 32, message = "Issue code must be between 3 and 32 characters")
        @Pattern(
                regexp = "^[A-Za-z0-9][A-Za-z0-9_-]*$",
                message = "Issue code must contain only letters, digits, underscores, or hyphens"
        )
        String issueCode,

        @NotBlank(message = "Title must not be blank")
        @Size(min = 3, max = 150, message = "Title must be between 3 and 150 characters")
        String title,

        @NotBlank(message = "Description must not be blank")
        @Size(min = 5, max = 4000, message = "Description must be between 5 and 4000 characters")
        String description,

        @NotNull(message = "Category ID must not be null")
        UUID categoryId,

        UUID departmentId,

        @NotNull(message = "Latitude must not be null")
        @DecimalMin(value = "-90.0", message = "Latitude must be >= -90.0")
        @DecimalMax(value = "90.0", message = "Latitude must be <= 90.0")
        BigDecimal latitude,

        @NotNull(message = "Longitude must not be null")
        @DecimalMin(value = "-180.0", message = "Longitude must be >= -180.0")
        @DecimalMax(value = "180.0", message = "Longitude must be <= 180.0")
        BigDecimal longitude,

        @Size(max = 300, message = "Location description must not exceed 300 characters")
        String locationDescription,

        @NotNull(message = "Priority must not be null")
        IssuePriority priority
) {
}
