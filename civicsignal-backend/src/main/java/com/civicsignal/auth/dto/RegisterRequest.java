package com.civicsignal.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request payload for public citizen registration.
 * Role is intentionally omitted; public registration always creates a {@code CITIZEN} account.
 */
public record RegisterRequest(
        @NotBlank(message = "Full name must not be blank")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
        String fullName,

        @NotBlank(message = "Email must not be blank")
        @Email(message = "Email format is invalid")
        @Size(max = 255, message = "Email must not exceed 255 characters")
        String email,

        @NotBlank(message = "Password must not be blank")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,72}$",
                message = "Password must contain at least one uppercase letter, one lowercase letter, and one digit"
        )
        String password,

        @Size(max = 20, message = "Phone number must not exceed 20 characters")
        @Pattern(
                regexp = "^(\\+?[0-9]{7,15})?$",
                message = "Phone number must contain 7 to 15 digits with an optional leading '+'"
        )
        String phoneNumber
) {
    @Override
    public String toString() {
        return "RegisterRequest{fullName='" + fullName + "', email='" + email + "'}";
    }
}
