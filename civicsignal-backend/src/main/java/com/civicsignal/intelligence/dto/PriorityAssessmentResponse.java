
package com.civicsignal.intelligence.dto;

import com.civicsignal.common.enums.IssuePriority;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Explainable rule-based priority assessment for a civic issue.
 */
public record PriorityAssessmentResponse(
        UUID civicIssueId,
        String issueCode,
        int totalScore,
        IssuePriority recommendedPriority,
        long linkedReportCount,
        long unresolvedDays,
        int categoryImpactPoints,
        int reportVolumePoints,
        int sensitiveLocationPoints,
        int unresolvedAgePoints,
        List<String> reasons,
        Instant assessedAt
) {
}

