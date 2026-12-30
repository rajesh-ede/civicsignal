package com.civicsignal.resolution.dto;

import com.civicsignal.common.enums.ResolutionStatus;
import com.civicsignal.issue.CivicIssue;
import com.civicsignal.resolution.Resolution;
import com.civicsignal.user.User;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for a {@link Resolution} submission and its review outcome.
 */
public record ResolutionResponse(
        UUID id,
        UUID civicIssueId,
        String civicIssueCode,
        UUID assignmentId,
        UUID submittedById,
        String submittedByName,
        String workDescription,
        ResolutionStatus status,
        Instant submittedAt,
        UUID reviewedById,
        String reviewedByName,
        Instant reviewedAt,
        String reviewRemarks,
        Instant createdAt,
        Instant updatedAt
) {
    public static ResolutionResponse from(Resolution resolution) {
        CivicIssue issue = resolution.getCivicIssue();
        User submittedBy = resolution.getSubmittedBy();
        User reviewedBy = resolution.getReviewedBy();
        return new ResolutionResponse(
                resolution.getId(),
                issue.getId(),
                issue.getIssueCode(),
                resolution.getAssignment().getId(),
                submittedBy.getId(),
                submittedBy.getFullName(),
                resolution.getWorkDescription(),
                resolution.getStatus(),
                resolution.getSubmittedAt(),
                reviewedBy != null ? reviewedBy.getId() : null,
                reviewedBy != null ? reviewedBy.getFullName() : null,
                resolution.getReviewedAt(),
                resolution.getReviewRemarks(),
                resolution.getCreatedAt(),
                resolution.getUpdatedAt()
        );
    }
}
