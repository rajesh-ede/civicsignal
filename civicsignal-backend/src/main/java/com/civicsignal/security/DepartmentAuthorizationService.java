package com.civicsignal.security;

import com.civicsignal.department.DepartmentMembershipRepository;
import com.civicsignal.security.jwt.JwtService;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Evaluates live department-scoped membership checks against PostgreSQL for
 * {@code DEPARTMENT_OFFICER} users.
 *
 * <p>Live account status ({@code ACTIVE}) and current role ({@code ROLE_DEPARTMENT_OFFICER})
 * are already verified once per request by
 * {@link com.civicsignal.security.jwt.LiveJwtAuthenticationConverter}, avoiding a duplicate
 * {@code users} table lookup.</p>
 */
@Component("departmentAuth")
public class DepartmentAuthorizationService {

    private final DepartmentMembershipRepository membershipRepository;

    public DepartmentAuthorizationService(DepartmentMembershipRepository membershipRepository) {
        this.membershipRepository = membershipRepository;
    }

    @Transactional(readOnly = true)
    public boolean hasActiveOfficerMembership(UUID departmentId, Authentication authentication) {
        if (departmentId == null || authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
            return false;
        }

        boolean isOfficer = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_DEPARTMENT_OFFICER".equals(authority.getAuthority()));
        if (!isOfficer) {
            return false;
        }

        String userIdClaim = jwt.getClaimAsString(JwtService.CLAIM_USER_ID);
        if (userIdClaim == null || userIdClaim.isBlank()) {
            return false;
        }

        UUID userId;
        try {
            userId = UUID.fromString(userIdClaim);
        } catch (IllegalArgumentException ex) {
            return false;
        }

        return membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(userId, departmentId);
    }
}
