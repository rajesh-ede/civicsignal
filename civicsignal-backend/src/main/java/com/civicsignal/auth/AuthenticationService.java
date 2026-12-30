package com.civicsignal.auth;

import com.civicsignal.auth.dto.AuthResponse;
import com.civicsignal.auth.dto.LoginRequest;
import com.civicsignal.auth.dto.RegisterRequest;
import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.ResourceNotFoundException;
import com.civicsignal.security.jwt.JwtService;
import com.civicsignal.user.User;
import com.civicsignal.user.UserService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates public citizen registration and credential-based login using
 * {@link UserService}, BCrypt {@link PasswordEncoder}, and {@link JwtService}.
 */
@Service
public class AuthenticationService {

    private static final String INVALID_CREDENTIALS_MESSAGE = "Invalid email or password";

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthenticationService(
            UserService userService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * Registers a new {@code CITIZEN} account with a BCrypt-encoded password and returns a JWT.
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String encodedPassword = passwordEncoder.encode(request.password());
        // Public registration is strictly limited to CITIZEN accounts.
        User user = userService.registerUser(
                request.fullName(),
                request.email(),
                encodedPassword,
                request.phoneNumber(),
                UserRole.CITIZEN
        );
        return issueAuthResponse(user);
    }

    /**
     * Authenticates an active user by email and password and returns a signed JWT.
     * Password verification runs before checking account status so unauthenticated
     * callers cannot enumerate account existence or status.
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user;
        try {
            user = userService.findByEmail(request.email());
        } catch (ResourceNotFoundException | BusinessRuleViolationException ex) {
            throw new BadCredentialsException(INVALID_CREDENTIALS_MESSAGE);
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException(INVALID_CREDENTIALS_MESSAGE);
        }

        if (user.getStatus() == AccountStatus.INACTIVE) {
            throw new DisabledException("User account is inactive");
        }
        if (user.getStatus() == AccountStatus.SUSPENDED) {
            throw new LockedException("User account is suspended");
        }

        return issueAuthResponse(user);
    }

    private AuthResponse issueAuthResponse(User user) {
        String token = jwtService.generateToken(user);
        return AuthResponse.bearer(
                token,
                jwtService.getExpirationSeconds(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole()
        );
    }
}
