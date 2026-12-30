package com.civicsignal.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request payload for authenticated self-service profile updates.
 * Role, status, and user ID are intentionally excluded so users cannot escalate privileges.
 */
public record UpdateUserRequest(
        @NotBlank(message = "Full name must not be blank")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
        String fullName,

        @NotBlank(message = "Email must not be blank")
        @Email(message = "Email format is invalid")
        @Size(max = 255, message = "Email must not exceed 255 characters")
        String email,

        @Size(max = 20, message = "Phone number must not exceed 20 characters")
        @Pattern(
                regexp = "^(\\+?[0-9]{7,15})?$",
                message = "Phone number must contain 7 to 15 digits with an optional leading '+'"
        )
        String phoneNumber
) {
}
