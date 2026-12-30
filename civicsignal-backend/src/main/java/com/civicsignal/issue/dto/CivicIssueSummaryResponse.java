package com.civicsignal.issue.dto;

import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.IssuePriority;
import com.civicsignal.department.Department;
import com.civicsignal.issue.CivicIssue;
import com.civicsignal.issue.IssueCategory;

import java.time.Instant;
import java.util.UUID;

/**
 * Lightweight summary DTO for paginated {@link CivicIssue} listings.
 */
public record CivicIssueSummaryResponse(
        UUID id,
        String issueCode,
        String title,
        String categoryCode,
        String departmentCode,
        IssuePriority priority,
        CivicIssueStatus status,
        Instant createdAt,
        Instant resolvedAt
) {
    public static CivicIssueSummaryResponse from(CivicIssue issue) {
        IssueCategory category = issue.getCategory();
        Department department = issue.getDepartment();
        return new CivicIssueSummaryResponse(
                issue.getId(),
                issue.getIssueCode(),
                issue.getTitle(),
                category.getCode(),
                department != null ? department.getCode() : null,
                issue.getPriority(),
                issue.getStatus(),
                issue.getCreatedAt(),
                issue.getResolvedAt()
        );
    }
}
