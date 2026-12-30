package com.civicsignal.report.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Request payload for submitting a citizen issue report.
 * Citizen identity is always taken from the authenticated JWT, never from the request body.
 */
public record CreateIssueReportRequest(
        @NotNull(message = "Category ID must not be null")
        UUID categoryId,

        @NotBlank(message = "Description must not be blank")
        @Size(min = 5, max = 4000, message = "Description must be between 5 and 4000 characters")
        String description,

        @NotNull(message = "Latitude must not be null")
        @DecimalMin(value = "-90.0", message = "Latitude must be >= -90.0")
        @DecimalMax(value = "90.0", message = "Latitude must be <= 90.0")
        BigDecimal latitude,

        @NotNull(message = "Longitude must not be null")
        @DecimalMin(value = "-180.0", message = "Longitude must be >= -180.0")
        @DecimalMax(value = "180.0", message = "Longitude must be <= 180.0")
        BigDecimal longitude,

        @Size(max = 300, message = "Location description must not exceed 300 characters")
        String locationDescription
) {
}
