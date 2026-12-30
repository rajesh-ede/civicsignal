package com.civicsignal.resolution.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for a {@code FIELD_WORKER} submitting resolution evidence for an assignment.
 */
public record SubmitResolutionRequest(
        @NotBlank(message = "Work description must not be blank")
        @Size(min = 5, max = 4000, message = "Work description must be between 5 and 4000 characters")
        String workDescription
) {
}
