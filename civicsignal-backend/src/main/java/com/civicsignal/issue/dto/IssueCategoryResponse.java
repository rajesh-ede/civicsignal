package com.civicsignal.issue.dto;

import com.civicsignal.department.Department;
import com.civicsignal.issue.IssueCategory;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for {@link IssueCategory}.
 */
public record IssueCategoryResponse(
        UUID id,
        String name,
        String code,
        String description,
        UUID defaultDepartmentId,
        String defaultDepartmentCode,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static IssueCategoryResponse from(IssueCategory category) {
        Department dept = category.getDefaultDepartment();
        return new IssueCategoryResponse(
                category.getId(),
                category.getName(),
                category.getCode(),
                category.getDescription(),
                dept != null ? dept.getId() : null,
                dept != null ? dept.getCode() : null,
                category.isActive(),
                category.getCreatedAt(),
                category.getUpdatedAt()
        );
    }
}
