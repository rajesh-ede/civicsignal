package com.civicsignal.security.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Externalized JWT configuration bound from {@code civicsignal.security.jwt.*}.
 * {@code secret} must be supplied via the {@code JWT_SECRET} environment variable
 * and must be at least 32 bytes (256 bits) for HMAC-SHA256 signing.
 */
@ConfigurationProperties(prefix = "civicsignal.security.jwt")
public class JwtProperties {

    private static final int MIN_SECRET_BYTES = 32;

    private final String secret;
    private final Duration expiration;
    private final String issuer;

    public JwtProperties(String secret, Duration expiration, String issuer) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET must be configured and non-blank");
        }
        if (secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET must be at least " + MIN_SECRET_BYTES + " bytes (256 bits) for HS256"
            );
        }
        if (expiration == null || expiration.isZero() || expiration.isNegative()) {
            throw new IllegalStateException("JWT_EXPIRATION must be a positive duration");
        }
        if (issuer == null || issuer.isBlank()) {
            throw new IllegalStateException("JWT_ISSUER must be non-blank");
        }

        this.secret = secret;
        this.expiration = expiration;
        this.issuer = issuer.trim();
    }

    public String getSecret() {
        return secret;
    }

    public Duration getExpiration() {
        return expiration;
    }

    public String getIssuer() {
        return issuer;
    }

    @Override
    public String toString() {
        return "JwtProperties{issuer='" + issuer + "', expiration=" + expiration + '}';
    }
}
