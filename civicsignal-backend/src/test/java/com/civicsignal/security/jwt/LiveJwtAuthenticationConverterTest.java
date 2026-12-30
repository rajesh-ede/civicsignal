package com.civicsignal.security.jwt;

import com.civicsignal.common.enums.UserRole;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LiveJwtAuthenticationConverterTest {

    private static final String DUMMY_HASH = "$2a$10$dummyHashForConverterTest000000000000000000000000000";

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private LiveJwtAuthenticationConverter converter;

    @Test
    void usesLiveDatabaseRoleInsteadOfStaleJwtRoleClaim() {
        UUID userId = UUID.randomUUID();
        User user = persistedUser(userId, "officer@example.com", UserRole.DEPARTMENT_OFFICER);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        // Token still claims CITIZEN, while DB role is now DEPARTMENT_OFFICER.
        Jwt jwt = buildJwt(userId.toString(), "officer@example.com", UserRole.CITIZEN.name());
        AbstractAuthenticationToken auth = converter.convert(jwt);

        assertEquals("officer@example.com", auth.getName());
        assertEquals(jwt, auth.getPrincipal());
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_DEPARTMENT_OFFICER")));
        assertTrue(auth.getAuthorities().stream()
                .noneMatch(a -> a.getAuthority().equals("ROLE_CITIZEN")));
    }

    @Test
    void rejectsInactiveSuspendedAndDeletedUsers() {
        UUID inactiveId = UUID.randomUUID();
        User inactive = persistedUser(inactiveId, "inactive@example.com", UserRole.CITIZEN);
        inactive.deactivate();
        when(userRepository.findById(inactiveId)).thenReturn(Optional.of(inactive));

        UUID suspendedId = UUID.randomUUID();
        User suspended = persistedUser(suspendedId, "suspended@example.com", UserRole.FIELD_WORKER);
        suspended.suspend();
        when(userRepository.findById(suspendedId)).thenReturn(Optional.of(suspended));

        UUID deletedId = UUID.randomUUID();
        when(userRepository.findById(deletedId)).thenReturn(Optional.empty());

        assertThrows(DisabledException.class,
                () -> converter.convert(buildJwt(inactiveId.toString(), "inactive@example.com", "CITIZEN")));
        assertThrows(LockedException.class,
                () -> converter.convert(buildJwt(suspendedId.toString(), "suspended@example.com", "FIELD_WORKER")));
        assertThrows(BadCredentialsException.class,
                () -> converter.convert(buildJwt(deletedId.toString(), "deleted@example.com", "CITIZEN")));
    }

    @Test
    void rejectsMismatchedSubjectAndInvalidIdentityClaims() {
        UUID userId = UUID.randomUUID();
        User user = persistedUser(userId, "real@example.com", UserRole.CITIZEN);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        assertThrows(BadCredentialsException.class,
                () -> converter.convert(buildJwt(userId.toString(), "impostor@example.com", "CITIZEN")));
        assertThrows(BadCredentialsException.class,
                () -> converter.convert(buildJwt("not-a-uuid", "real@example.com", "CITIZEN")));
        assertThrows(BadCredentialsException.class,
                () -> converter.convert(buildJwt("", "real@example.com", "CITIZEN")));
        assertThrows(BadCredentialsException.class,
                () -> converter.convert(buildJwt(userId.toString(), "   ", "CITIZEN")));
    }

    private static Jwt buildJwt(String userId, String subject, String role) {
        Instant now = Instant.now();
        return Jwt.withTokenValue("test-token-value")
                .header("alg", "HS256")
                .issuer("civicsignal-backend")
                .subject(subject)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .claim(JwtService.CLAIM_USER_ID, userId)
                .claim(JwtService.CLAIM_ROLE, role)
                .build();
    }

    private static User persistedUser(UUID id, String email, UserRole role) {
        User user = new User("Test User", email, DUMMY_HASH, null, role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
