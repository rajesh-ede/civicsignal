package com.civicsignal.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for user login.
 */
public record LoginRequest(
        @NotBlank(message = "Email must not be blank")
        @Email(message = "Email format is invalid")
        @Size(max = 255, message = "Email must not exceed 255 characters")
        String email,

        @NotBlank(message = "Password must not be blank")
        @Size(max = 72, message = "Password must not exceed 72 characters")
        String password
) {
    @Override
    public String toString() {
        return "LoginRequest{email='" + email + "'}";
    }
}
