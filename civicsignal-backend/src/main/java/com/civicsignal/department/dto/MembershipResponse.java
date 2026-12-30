package com.civicsignal.department.dto;

import com.civicsignal.common.enums.UserRole;
import com.civicsignal.department.Department;
import com.civicsignal.department.DepartmentMembership;
import com.civicsignal.user.User;

import java.time.Instant;
import java.util.UUID;

/**
 * Response representation of a historical or active department membership.
 * Never exposes password hashes or authentication secrets.
 */
public record MembershipResponse(
        UUID id,
        UUID userId,
        String userFullName,
        String userEmail,
        UserRole userRole,
        UUID departmentId,
        String departmentName,
        String departmentCode,
        boolean primary,
        boolean active,
        Instant joinedAt,
        Instant endedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static MembershipResponse from(DepartmentMembership membership) {
        User user = membership.getUser();
        Department department = membership.getDepartment();
        return new MembershipResponse(
                membership.getId(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                department.getId(),
                department.getName(),
                department.getCode(),
                membership.isPrimary(),
                membership.isActive(),
                membership.getJoinedAt(),
                membership.getEndedAt(),
                membership.getCreatedAt(),
                membership.getUpdatedAt()
        );
    }
}
