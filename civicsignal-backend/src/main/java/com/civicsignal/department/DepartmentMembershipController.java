package com.civicsignal.department;

import com.civicsignal.common.exception.ResourceNotFoundException;
import com.civicsignal.department.dto.EndMembershipRequest;
import com.civicsignal.department.dto.MembershipRequest;
import com.civicsignal.department.dto.MembershipResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

/**
 * Exposes department membership endpoints scoped to {@code /api/departments/{departmentId}/memberships}.
 *
 * <p>{@code ADMIN} has full management access. {@code DEPARTMENT_OFFICER} has read-only access
 * strictly limited to departments where they hold an active membership. {@code FIELD_WORKER}
 * and {@code CITIZEN} cannot access these endpoints.</p>
 */
@RestController
@RequestMapping("/api/departments/{departmentId}/memberships")
public class DepartmentMembershipController {

    private final DepartmentMembershipService membershipService;

    public DepartmentMembershipController(DepartmentMembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MembershipResponse> assignMembership(
            @PathVariable UUID departmentId,
            @Valid @RequestBody MembershipRequest request
    ) {
        Instant joinedAt = request.joinedAt() != null ? request.joinedAt() : Instant.now();
        DepartmentMembership created = membershipService.assignMembership(
                request.userId(),
                departmentId,
                request.primary(),
                joinedAt
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(MembershipResponse.from(created));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or (hasRole('DEPARTMENT_OFFICER') and @departmentAuth.hasActiveOfficerMembership(#departmentId, authentication))")
    public ResponseEntity<Page<MembershipResponse>> listMemberships(
            @PathVariable UUID departmentId,
            @RequestParam(defaultValue = "true") boolean activeOnly,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        Page<DepartmentMembership> page = activeOnly
                ? membershipService.findActiveByDepartment(departmentId, pageable)
                : membershipService.findHistoryByDepartment(departmentId, pageable);
        return ResponseEntity.ok(page.map(MembershipResponse::from));
    }

    @GetMapping("/{membershipId}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('DEPARTMENT_OFFICER') and @departmentAuth.hasActiveOfficerMembership(#departmentId, authentication))")
    public ResponseEntity<MembershipResponse> getMembershipById(
            @PathVariable UUID departmentId,
            @PathVariable UUID membershipId
    ) {
        DepartmentMembership membership = requireMembershipInDepartment(departmentId, membershipId);
        return ResponseEntity.ok(MembershipResponse.from(membership));
    }

    @PatchMapping("/{membershipId}/end")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MembershipResponse> endMembership(
            @PathVariable UUID departmentId,
            @PathVariable UUID membershipId,
            @RequestBody(required = false) EndMembershipRequest request
    ) {
        requireMembershipInDepartment(departmentId, membershipId);
        Instant endedAt = (request != null && request.endedAt() != null)
                ? request.endedAt()
                : Instant.now();
        DepartmentMembership ended = membershipService.endMembership(membershipId, endedAt);
        return ResponseEntity.ok(MembershipResponse.from(ended));
    }

    @PatchMapping("/{membershipId}/primary")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MembershipResponse> setPrimaryMembership(
            @PathVariable UUID departmentId,
            @PathVariable UUID membershipId
    ) {
        DepartmentMembership existing = requireMembershipInDepartment(departmentId, membershipId);
        DepartmentMembership updated = membershipService.setPrimaryDepartment(
                existing.getUser().getId(),
                membershipId
        );
        return ResponseEntity.ok(MembershipResponse.from(updated));
    }

    private DepartmentMembership requireMembershipInDepartment(UUID departmentId, UUID membershipId) {
        DepartmentMembership membership = membershipService.findById(membershipId);
        if (!membership.getDepartment().getId().equals(departmentId)) {
            throw new ResourceNotFoundException(
                    "Department membership " + membershipId + " not found in department " + departmentId
            );
        }
        return membership;
    }
}
