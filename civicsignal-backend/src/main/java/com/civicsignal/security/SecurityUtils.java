package com.civicsignal.security;

import com.civicsignal.security.jwt.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

/**
 * Shared helper for extracting the authenticated user's UUID from a validated {@link Jwt}.
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static UUID extractAuthenticatedUserId(Jwt jwt) {
        if (jwt == null) {
            throw new BadCredentialsException("Authentication token is required");
        }
        String userIdClaim = jwt.getClaimAsString(JwtService.CLAIM_USER_ID);
        if (userIdClaim == null || userIdClaim.isBlank()) {
            throw new BadCredentialsException("Authentication token is missing user identity");
        }
        try {
            return UUID.fromString(userIdClaim);
        } catch (IllegalArgumentException ex) {
            throw new BadCredentialsException("Authentication token contains an invalid user identity");
        }
    }
}
