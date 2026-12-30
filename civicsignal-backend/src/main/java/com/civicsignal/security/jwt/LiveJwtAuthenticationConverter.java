package com.civicsignal.security.jwt;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Converts a cryptographically validated {@link Jwt} into a {@link JwtAuthenticationToken}
 * backed by live PostgreSQL user state.
 *
 * <p>Validates identity consistency ({@code userId} UUID and {@code sub} email belong to
 * the same account), enforces {@link AccountStatus#ACTIVE}, and populates authorities strictly
 * from the current database role rather than potentially stale JWT role claims.</p>
 *
 * <p>Performance note: executes one primary-key lookup on {@code users(id)} per authenticated
 * request. Unauthenticated public endpoints do not invoke this converter. No caching is used
 * so suspensions, deactivations, deletions, and role changes take effect immediately.</p>
 */
@Component
public class LiveJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository userRepository;

    public LiveJwtAuthenticationConverter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public AbstractAuthenticationToken convert(Jwt jwt) {
        UUID userId = parseUserId(jwt);
        String subjectEmail = parseSubjectEmail(jwt);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("Invalid authentication token"));

        if (!user.getEmail().equals(subjectEmail)) {
            throw new BadCredentialsException("Invalid authentication token");
        }

        if (user.getStatus() == AccountStatus.INACTIVE) {
            throw new DisabledException("User account is inactive");
        }
        if (user.getStatus() == AccountStatus.SUSPENDED) {
            throw new LockedException("User account is suspended");
        }

        // Always grant authorities from the live database role, never from stale JWT claims.
        SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + user.getRole().name());
        return new JwtAuthenticationToken(jwt, List.of(authority), user.getEmail());
    }

    private static UUID parseUserId(Jwt jwt) {
        String userIdClaim = jwt.getClaimAsString(JwtService.CLAIM_USER_ID);
        if (userIdClaim == null || userIdClaim.isBlank()) {
            throw new BadCredentialsException("Invalid authentication token");
        }
        try {
            return UUID.fromString(userIdClaim);
        } catch (IllegalArgumentException ex) {
            throw new BadCredentialsException("Invalid authentication token");
        }
    }

    private static String parseSubjectEmail(Jwt jwt) {
        String subject = jwt.getSubject();
        if (subject == null || subject.isBlank()) {
            throw new BadCredentialsException("Invalid authentication token");
        }
        return subject.trim().toLowerCase(Locale.ROOT);
    }
}
