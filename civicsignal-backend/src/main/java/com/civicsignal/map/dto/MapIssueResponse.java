package com.civicsignal.map.dto;

import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.IssuePriority;
import com.civicsignal.issue.CivicIssue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MapIssueResponse(
        UUID id,
        String issueCode,
        String title,
        BigDecimal latitude,
        BigDecimal longitude,
        String locationDescription,
        String categoryName,
        String departmentName,
        IssuePriority priority,
        CivicIssueStatus status,
        Instant createdAt
) {

    public static MapIssueResponse from(CivicIssue issue) {

        return new MapIssueResponse(
                issue.getId(),
                issue.getIssueCode(),
                issue.getTitle(),
                issue.getLatitude(),
                issue.getLongitude(),
                issue.getLocationDescription(),
                issue.getCategory().getName(),
                issue.getDepartment() != null
                        ? issue.getDepartment().getName()
                        : null,
                issue.getPriority(),
                issue.getStatus(),
                issue.getCreatedAt()
        );
    }
}

