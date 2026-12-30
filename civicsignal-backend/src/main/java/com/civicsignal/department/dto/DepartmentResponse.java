package com.civicsignal.department.dto;

import com.civicsignal.department.Department;

import java.time.Instant;
import java.util.UUID;

/**
 * Response representation of a municipal department.
 */
public record DepartmentResponse(
        UUID id,
        String name,
        String code,
        String description,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static DepartmentResponse from(Department department) {
        return new DepartmentResponse(
                department.getId(),
                department.getName(),
                department.getCode(),
                department.getDescription(),
                department.isActive(),
                department.getCreatedAt(),
                department.getUpdatedAt()
        );
    }
}
