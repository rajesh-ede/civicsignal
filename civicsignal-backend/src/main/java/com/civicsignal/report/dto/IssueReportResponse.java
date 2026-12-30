package com.civicsignal.report.dto;

import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.IssueReportStatus;
import com.civicsignal.issue.CivicIssue;
import com.civicsignal.issue.IssueCategory;
import com.civicsignal.report.IssueReport;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Detailed response DTO for a citizen {@link IssueReport}.
 * Includes linked {@link CivicIssue} tracking status when available without exposing sensitive data.
 */
public record IssueReportResponse(
        UUID id,
        UUID citizenId,
        UUID civicIssueId,
        String civicIssueCode,
        CivicIssueStatus civicIssueStatus,
        UUID categoryId,
        String categoryCode,
        String categoryName,
        String description,
        BigDecimal latitude,
        BigDecimal longitude,
        String locationDescription,
        IssueReportStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static IssueReportResponse from(IssueReport report) {
        CivicIssue issue = report.getCivicIssue();
        IssueCategory category = report.getCategory();
        return new IssueReportResponse(
                report.getId(),
                report.getCitizen().getId(),
                issue != null ? issue.getId() : null,
                issue != null ? issue.getIssueCode() : null,
                issue != null ? issue.getStatus() : null,
                category.getId(),
                category.getCode(),
                category.getName(),
                report.getDescription(),
                report.getLatitude(),
                report.getLongitude(),
                report.getLocationDescription(),
                report.getStatus(),
                report.getCreatedAt(),
                report.getUpdatedAt()
        );
    }
}
