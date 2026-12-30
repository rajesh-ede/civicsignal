package com.civicsignal.security.jwt;

import com.civicsignal.common.enums.UserRole;
import com.civicsignal.config.SecurityConfig;
import com.civicsignal.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String TEST_SECRET = "test-jwt-secret-key-with-at-least-32-bytes-length!";
    private static final String OTHER_SECRET = "different-secret-key-with-at-least-32-bytes-length!";
    private static final String ISSUER = "civicsignal-test-issuer";
    private static final String DUMMY_HASH = "$2a$10$dummyHashForJwtUnitTestOnly000000000000000000000000";

    private JwtProperties properties;
    private JwtService jwtService;
    private User user;
    private UUID userId;

    @BeforeEach
    void setUp() {
        SecurityConfig securityConfig = new SecurityConfig("http://localhost:5173");
        properties = new JwtProperties(TEST_SECRET, Duration.ofHours(1), ISSUER);
        JwtEncoder encoder = securityConfig.jwtEncoder(properties);
        JwtDecoder decoder = securityConfig.jwtDecoder(properties);
        jwtService = new JwtService(encoder, decoder, properties);

        userId = UUID.randomUUID();
        user = new User("Jwt User", "jwt.user@example.com", DUMMY_HASH, null, UserRole.DEPARTMENT_OFFICER);
        ReflectionTestUtils.setField(user, "id", userId);
    }

    @Test
    void generatesAndValidatesTokenWithExpectedClaims() {
        String token = jwtService.generateToken(user);
        Jwt decoded = jwtService.decodeAndValidate(token);

        assertEquals("jwt.user@example.com", decoded.getSubject());
        assertEquals(userId.toString(), decoded.getClaimAsString(JwtService.CLAIM_USER_ID));
        assertEquals(UserRole.DEPARTMENT_OFFICER.name(), decoded.getClaimAsString(JwtService.CLAIM_ROLE));
        assertEquals(ISSUER, decoded.getClaimAsString("iss"));
        assertNotNull(decoded.getIssuedAt());
        assertNotNull(decoded.getExpiresAt());
        assertEquals(3600L, jwtService.getExpirationSeconds());
    }

    @Test
    void rejectsExpiredToken() {
        Instant issuedAt = Instant.now().minus(Duration.ofMinutes(10));
        Instant expiresAt = Instant.now().minus(Duration.ofMinutes(2));
        String expiredToken = jwtService.generateToken(user, issuedAt, expiresAt);

        assertThrows(JwtException.class, () -> jwtService.decodeAndValidate(expiredToken));
    }

    @Test
    void rejectsTokenWithInvalidSignature() {
        SecurityConfig securityConfig = new SecurityConfig("http://localhost:5173");
        JwtProperties otherProps = new JwtProperties(OTHER_SECRET, Duration.ofHours(1), ISSUER);
        JwtService otherJwtService = new JwtService(
                securityConfig.jwtEncoder(otherProps),
                securityConfig.jwtDecoder(otherProps),
                otherProps
        );

        String tokenFromOtherKey = otherJwtService.generateToken(user);
        assertThrows(JwtException.class, () -> jwtService.decodeAndValidate(tokenFromOtherKey));
    }

    @Test
    void rejectsTokenWithInvalidIssuer() {
        SecurityConfig securityConfig = new SecurityConfig("http://localhost:5173");
        JwtProperties wrongIssuerProps = new JwtProperties(TEST_SECRET, Duration.ofHours(1), "wrong-issuer");
        JwtService wrongIssuerService = new JwtService(
                securityConfig.jwtEncoder(wrongIssuerProps),
                securityConfig.jwtDecoder(wrongIssuerProps),
                wrongIssuerProps
        );

        String tokenWithWrongIssuer = wrongIssuerService.generateToken(user);
        assertThrows(JwtException.class, () -> jwtService.decodeAndValidate(tokenWithWrongIssuer));
    }

    @Test
    void rejectsMalformedToken() {
        assertThrows(JwtException.class, () -> jwtService.decodeAndValidate("not.a.valid.jwt"));
        assertThrows(JwtException.class, () -> jwtService.decodeAndValidate("garbage"));
    }

    @Test
    void rejectsWeakOrMissingJwtSecret() {
        assertThrows(IllegalStateException.class,
                () -> new JwtProperties("too-short-secret", Duration.ofHours(1), ISSUER));
        assertThrows(IllegalStateException.class,
                () -> new JwtProperties("   ", Duration.ofHours(1), ISSUER));
        assertThrows(IllegalStateException.class,
                () -> new JwtProperties(TEST_SECRET, Duration.ZERO, ISSUER));
        assertThrows(IllegalStateException.class,
                () -> new JwtProperties(TEST_SECRET, Duration.ofHours(1), " "));
    }
}
