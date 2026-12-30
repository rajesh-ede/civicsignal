package com.civicsignal.auth;

import com.civicsignal.auth.dto.AuthResponse;
import com.civicsignal.auth.dto.LoginRequest;
import com.civicsignal.auth.dto.RegisterRequest;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.common.exception.ResourceAlreadyExistsException;
import com.civicsignal.common.exception.ResourceNotFoundException;
import com.civicsignal.security.jwt.JwtService;
import com.civicsignal.user.User;
import com.civicsignal.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private UserService userService;

    @Mock
    private JwtService jwtService;

    private PasswordEncoder passwordEncoder;
    private AuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authenticationService = new AuthenticationService(userService, passwordEncoder, jwtService);
    }

    @Test
    void bcryptEncodesDiffersFromPlaintextAndMatchesCorrectly() {
        String raw = "SecurePass1";
        String hash = passwordEncoder.encode(raw);

        assertNotEquals(raw, hash);
        assertTrue(passwordEncoder.matches(raw, hash));
        assertFalse(passwordEncoder.matches("WrongPass1", hash));
    }

    @Test
    void registersCitizenWithBcryptHashAndReturnsBearerAuthResponse() {
        RegisterRequest request = new RegisterRequest(
                "Asha Citizen",
                "asha@example.com",
                "StrongPass1",
                "+919876543210"
        );
        UUID userId = UUID.randomUUID();
        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);

        when(userService.registerUser(
                eq("Asha Citizen"),
                eq("asha@example.com"),
                hashCaptor.capture(),
                eq("+919876543210"),
                eq(UserRole.CITIZEN)
        )).thenAnswer(inv -> {
            User created = new User(
                    inv.getArgument(0),
                    inv.getArgument(1),
                    inv.getArgument(2),
                    inv.getArgument(3),
                    inv.getArgument(4)
            );
            ReflectionTestUtils.setField(created, "id", userId);
            return created;
        });
        when(jwtService.generateToken(any(User.class))).thenReturn("signed-jwt-token");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);

        AuthResponse response = authenticationService.register(request);

        String savedHash = hashCaptor.getValue();
        assertNotEquals("StrongPass1", savedHash);
        assertTrue(passwordEncoder.matches("StrongPass1", savedHash));
        assertEquals("Bearer", response.tokenType());
        assertEquals("signed-jwt-token", response.accessToken());
        assertEquals(3600L, response.expiresIn());
        assertEquals(userId, response.userId());
        assertEquals(UserRole.CITIZEN, response.role());
        assertFalse(response.toString().contains(savedHash));
    }

    @Test
    void propagatesDuplicateEmailDuringRegistration() {
        RegisterRequest request = new RegisterRequest("Dup User", "dup@example.com", "StrongPass1", null);
        when(userService.registerUser(any(), any(), any(), any(), eq(UserRole.CITIZEN)))
                .thenThrow(new ResourceAlreadyExistsException("A user with this email already exists"));

        assertThrows(ResourceAlreadyExistsException.class, () -> authenticationService.register(request));
    }

    @Test
    void logsInActiveUserWithValidCredentials() {
        String encoded = passwordEncoder.encode("StrongPass1");
        User user = persistedUser(UUID.randomUUID(), "login@example.com", encoded, UserRole.CITIZEN);
        when(userService.findByEmail("login@example.com")).thenReturn(user);
        when(jwtService.generateToken(user)).thenReturn("login-jwt");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);

        AuthResponse response = authenticationService.login(new LoginRequest("login@example.com", "StrongPass1"));

        assertEquals("login-jwt", response.accessToken());
        assertEquals(UserRole.CITIZEN, response.role());
        verify(jwtService).generateToken(user);
    }

    @Test
    void rejectsUnknownEmailAndWrongPasswordWithIdenticalGenericMessage() {
        String encoded = passwordEncoder.encode("StrongPass1");
        User user = persistedUser(UUID.randomUUID(), "known@example.com", encoded, UserRole.CITIZEN);
        when(userService.findByEmail("unknown@example.com"))
                .thenThrow(new ResourceNotFoundException("not found"));
        when(userService.findByEmail("known@example.com")).thenReturn(user);

        BadCredentialsException unknownEx = assertThrows(BadCredentialsException.class,
                () -> authenticationService.login(new LoginRequest("unknown@example.com", "StrongPass1")));
        BadCredentialsException wrongPassEx = assertThrows(BadCredentialsException.class,
                () -> authenticationService.login(new LoginRequest("known@example.com", "WrongPass9")));

        assertEquals(unknownEx.getMessage(), wrongPassEx.getMessage());
    }

    @Test
    void rejectsInactiveAndSuspendedAccountsOnLogin() {
        String encoded = passwordEncoder.encode("StrongPass1");
        User inactive = persistedUser(UUID.randomUUID(), "inactive@example.com", encoded, UserRole.CITIZEN);
        inactive.deactivate();
        User suspended = persistedUser(UUID.randomUUID(), "suspended@example.com", encoded, UserRole.FIELD_WORKER);
        suspended.suspend();

        when(userService.findByEmail("inactive@example.com")).thenReturn(inactive);
        when(userService.findByEmail("suspended@example.com")).thenReturn(suspended);

        assertThrows(DisabledException.class,
                () -> authenticationService.login(new LoginRequest("inactive@example.com", "StrongPass1")));
        assertThrows(LockedException.class,
                () -> authenticationService.login(new LoginRequest("suspended@example.com", "StrongPass1")));
    }

    private static User persistedUser(UUID id, String email, String hash, UserRole role) {
        User user = new User("Test User", email, hash, null, role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
