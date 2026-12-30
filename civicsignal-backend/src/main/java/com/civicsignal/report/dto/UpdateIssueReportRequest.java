package com.civicsignal.report.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating permitted descriptive details of a citizen's own report.
 */
public record UpdateIssueReportRequest(
        @NotBlank(message = "Description must not be blank")
        @Size(min = 5, max = 4000, message = "Description must be between 5 and 4000 characters")
        String description,

        @Size(max = 300, message = "Location description must not exceed 300 characters")
        String locationDescription
) {
}
