package com.civicsignal.issue.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating permitted descriptive details on an open {@code CivicIssue}.
 */
public record UpdateCivicIssueRequest(
        @NotBlank(message = "Title must not be blank")
        @Size(min = 3, max = 150, message = "Title must be between 3 and 150 characters")
        String title,

        @NotBlank(message = "Description must not be blank")
        @Size(min = 5, max = 4000, message = "Description must be between 5 and 4000 characters")
        String description,

        @Size(max = 300, message = "Location description must not exceed 300 characters")
        String locationDescription
) {
}
