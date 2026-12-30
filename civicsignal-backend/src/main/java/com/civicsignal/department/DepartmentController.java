
package com.civicsignal.department;

import com.civicsignal.department.dto.DepartmentRequest;
import com.civicsignal.department.dto.DepartmentResponse;
import com.civicsignal.department.dto.MembershipResponse;
import com.civicsignal.department.dto.UpdateDepartmentRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import com.civicsignal.security.jwt.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Exposes municipal department APIs.
 */
@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentService departmentService;
    private final DepartmentMembershipService membershipService;

    public DepartmentController(
            DepartmentService departmentService,
            DepartmentMembershipService membershipService
    ) {
        this.departmentService = departmentService;
        this.membershipService = membershipService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentResponse> createDepartment(
            @Valid @RequestBody DepartmentRequest request
    ) {
        Department created = departmentService.createDepartment(
                request.name(),
                request.code(),
                request.description()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(DepartmentResponse.from(created));
    }

    @GetMapping
public ResponseEntity<Page<DepartmentResponse>> listDepartments(
        @PageableDefault(size = 20) Pageable pageable
) {
    Page<DepartmentResponse> page = departmentService.findAll(pageable)
            .map(DepartmentResponse::from);

    return ResponseEntity.ok(page);
}

   @GetMapping("/active")
public ResponseEntity<Page<DepartmentResponse>> listActiveDepartments(
        @PageableDefault(size = 20) Pageable pageable
) {
    Page<DepartmentResponse> page = departmentService.findActiveDepartments(pageable)
            .map(DepartmentResponse::from);

    return ResponseEntity.ok(page);
}

    /**
     * Returns the authenticated department officer's active memberships.
     */
    @GetMapping("/me/memberships")
    @PreAuthorize("hasRole('DEPARTMENT_OFFICER')")
    public ResponseEntity<List<MembershipResponse>> getMyMemberships(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID currentUserId = extractAuthenticatedUserId(jwt);

        List<MembershipResponse> memberships = membershipService
                .findActiveByUser(currentUserId)
                .stream()
                .map(MembershipResponse::from)
                .toList();

        return ResponseEntity.ok(memberships);
    }

    @GetMapping("/{departmentId}")
    public ResponseEntity<DepartmentResponse> getDepartmentById(
            @PathVariable UUID departmentId
    ) {
        return ResponseEntity.ok(
                DepartmentResponse.from(departmentService.findById(departmentId))
        );
    }

    @PatchMapping("/{departmentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentResponse> updateDepartment(
            @PathVariable UUID departmentId,
            @Valid @RequestBody UpdateDepartmentRequest request
    ) {
        Department updated = departmentService.updateDepartment(
                departmentId,
                request.name(),
                request.code(),
                request.description()
        );

        return ResponseEntity.ok(DepartmentResponse.from(updated));
    }

    @PatchMapping("/{departmentId}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentResponse> activateDepartment(
            @PathVariable UUID departmentId
    ) {
        return ResponseEntity.ok(
                DepartmentResponse.from(departmentService.activateDepartment(departmentId))
        );
    }

    @PatchMapping("/{departmentId}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentResponse> deactivateDepartment(
            @PathVariable UUID departmentId
    ) {
        return ResponseEntity.ok(
                DepartmentResponse.from(departmentService.deactivateDepartment(departmentId))
        );
    }

    private static UUID extractAuthenticatedUserId(Jwt jwt) {
        if (jwt == null) {
            throw new BadCredentialsException("Authentication token is required");
        }

        String userIdClaim = jwt.getClaimAsString(JwtService.CLAIM_USER_ID);

        if (userIdClaim == null || userIdClaim.isBlank()) {
            throw new BadCredentialsException(
                    "Authentication token is missing user identity"
            );
        }

        try {
            return UUID.fromString(userIdClaim);
        } catch (IllegalArgumentException ex) {
            throw new BadCredentialsException(
                    "Authentication token contains an invalid user identity"
            );
        }
    }
}
