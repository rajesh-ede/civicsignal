package com.civicsignal.assignment.dto;

import com.civicsignal.assignment.Assignment;
import com.civicsignal.common.enums.AssignmentStatus;
import com.civicsignal.issue.CivicIssue;
import com.civicsignal.user.User;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for a work {@link Assignment}.
 */
public record AssignmentResponse(
        UUID id,
        UUID civicIssueId,
        String civicIssueCode,
        UUID fieldWorkerId,
        String fieldWorkerName,
        UUID assignedById,
        String assignedByName,
        AssignmentStatus status,
        Instant assignedAt,
        Instant startedAt,
        Instant completedAt,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {
    public static AssignmentResponse from(Assignment assignment) {
        CivicIssue issue = assignment.getCivicIssue();
        User worker = assignment.getFieldWorker();
        User assignedBy = assignment.getAssignedBy();
        return new AssignmentResponse(
                assignment.getId(),
                issue.getId(),
                issue.getIssueCode(),
                worker.getId(),
                worker.getFullName(),
                assignedBy.getId(),
                assignedBy.getFullName(),
                assignment.getStatus(),
                assignment.getAssignedAt(),
                assignment.getStartedAt(),
                assignment.getCompletedAt(),
                assignment.getNotes(),
                assignment.getCreatedAt(),
                assignment.getUpdatedAt()
        );
    }
}
