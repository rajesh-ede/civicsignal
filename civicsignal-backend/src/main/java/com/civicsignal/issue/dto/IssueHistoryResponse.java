
package com.civicsignal.issue.dto;

import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.issue.IssueHistory;

import java.time.Instant;
import java.util.UUID;

public record IssueHistoryResponse(
        UUID id,
        UUID civicIssueId,
        UUID actorId,
        String actorName,
        CivicIssueStatus previousStatus,
        CivicIssueStatus newStatus,
        String action,
        Instant occurredAt
) {

    public static IssueHistoryResponse from(IssueHistory history) {

        return new IssueHistoryResponse(
                history.getId(),
                history.getCivicIssue().getId(),
                history.getActor() != null
                        ? history.getActor().getId()
                        : null,
                history.getActor() != null
                        ? history.getActor().getFullName()
                        : null,
                history.getPreviousStatus(),
                history.getNewStatus(),
                history.getAction(),
                history.getOccurredAt()
        );
    }
}

