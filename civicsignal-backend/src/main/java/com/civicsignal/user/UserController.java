package com.civicsignal.user;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.security.jwt.JwtService;
import com.civicsignal.user.dto.ChangeUserRoleRequest;
import com.civicsignal.user.dto.ChangeUserStatusRequest;
import com.civicsignal.user.dto.UpdateUserRequest;
import com.civicsignal.user.dto.UserProfileResponse;
import com.civicsignal.user.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Exposes administrative user-management APIs ({@code ADMIN} only) and authenticated
 * self-service profile endpoints ({@code /api/users/me}).
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getCurrentUserProfile(@AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = extractAuthenticatedUserId(jwt);
        User user = userService.findById(currentUserId);
        return ResponseEntity.ok(UserProfileResponse.from(user));
    }

    @PatchMapping("/me")
    public ResponseEntity<UserProfileResponse> updateCurrentUserProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        UUID currentUserId = extractAuthenticatedUserId(jwt);
        User updated = userService.updateProfile(
                currentUserId,
                request.fullName(),
                request.email(),
                request.phoneNumber()
        );
        return ResponseEntity.ok(UserProfileResponse.from(updated));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<UserResponse>> listUsers(
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) AccountStatus status,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        Page<User> page;
        if (role != null && status != null) {
            page = userService.findByRoleAndStatus(role, status, pageable);
        } else if (role != null) {
            page = userService.findByRole(role, pageable);
        } else if (status != null) {
            page = userService.findByStatus(status, pageable);
        } else {
            page = userService.findAll(pageable);
        }
        return ResponseEntity.ok(page.map(UserResponse::from));
    }

    @GetMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> getUserById(@PathVariable UUID userId) {
        return ResponseEntity.ok(UserResponse.from(userService.findById(userId)));
    }

    @PatchMapping("/{userId}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> changeUserRole(
            @PathVariable UUID userId,
            @Valid @RequestBody ChangeUserRoleRequest request
    ) {
        User updated = userService.changeRole(userId, request.role());
        return ResponseEntity.ok(UserResponse.from(updated));
    }

    @PatchMapping("/{userId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> changeUserStatus(
            @PathVariable UUID userId,
            @Valid @RequestBody ChangeUserStatusRequest request
    ) {
        User updated = switch (request.status()) {
            case ACTIVE -> userService.activateUser(userId);
            case INACTIVE -> userService.deactivateUser(userId);
            case SUSPENDED -> userService.suspendUser(userId);
        };
        return ResponseEntity.ok(UserResponse.from(updated));
    }

    private static UUID extractAuthenticatedUserId(Jwt jwt) {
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
