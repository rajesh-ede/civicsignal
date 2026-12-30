package com.civicsignal.report.dto;

import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.IssueReportStatus;
import com.civicsignal.issue.CivicIssue;
import com.civicsignal.issue.IssueCategory;
import com.civicsignal.report.IssueReport;

import java.time.Instant;
import java.util.UUID;

/**
 * Lightweight summary DTO for paginated citizen report listings.
 */
public record IssueReportSummaryResponse(
        UUID id,
        String categoryCode,
        String categoryName,
        UUID civicIssueId,
        String civicIssueCode,
        CivicIssueStatus civicIssueStatus,
        IssueReportStatus status,
        Instant createdAt
) {
    public static IssueReportSummaryResponse from(IssueReport report) {
        CivicIssue issue = report.getCivicIssue();
        IssueCategory category = report.getCategory();
        return new IssueReportSummaryResponse(
                report.getId(),
                category.getCode(),
                category.getName(),
                issue != null ? issue.getId() : null,
                issue != null ? issue.getIssueCode() : null,
                issue != null ? issue.getStatus() : null,
                report.getStatus(),
                report.getCreatedAt()
        );
    }
}
