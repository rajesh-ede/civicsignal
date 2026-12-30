package com.civicsignal.issue.dto;

import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.IssuePriority;
import com.civicsignal.department.Department;
import com.civicsignal.issue.CivicIssue;
import com.civicsignal.issue.IssueCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Full response DTO for a {@link CivicIssue}. Contains no citizen PII.
 */
public record CivicIssueResponse(
        UUID id,
        String issueCode,
        String title,
        String description,
        UUID categoryId,
        String categoryCode,
        String categoryName,
        UUID departmentId,
        String departmentCode,
        String departmentName,
        BigDecimal latitude,
        BigDecimal longitude,
        String locationDescription,
        IssuePriority priority,
        CivicIssueStatus status,
        Instant createdAt,
        Instant updatedAt,
        Instant resolvedAt
) {
    public static CivicIssueResponse from(CivicIssue issue) {
        IssueCategory category = issue.getCategory();
        Department department = issue.getDepartment();
        return new CivicIssueResponse(
                issue.getId(),
                issue.getIssueCode(),
                issue.getTitle(),
                issue.getDescription(),
                category.getId(),
                category.getCode(),
                category.getName(),
                department != null ? department.getId() : null,
                department != null ? department.getCode() : null,
                department != null ? department.getName() : null,
                issue.getLatitude(),
                issue.getLongitude(),
                issue.getLocationDescription(),
                issue.getPriority(),
                issue.getStatus(),
                issue.getCreatedAt(),
                issue.getUpdatedAt(),
                issue.getResolvedAt()
        );
    }
}
