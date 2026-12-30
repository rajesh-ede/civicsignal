package com.civicsignal.analytics.dto;

import java.util.Map;

public record AnalyticsDashboardResponse(
        long totalCivicIssues,
        long totalCitizenReports,
        long totalAssignments,
        long totalResolutions,
        long totalUsers,

        Map<String, Long> issueStatusDistribution,
        Map<String, Long> issuePriorityDistribution,
        Map<String, Long> reportStatusDistribution,
        Map<String, Long> assignmentStatusDistribution,
        Map<String, Long> resolutionStatusDistribution,
        Map<String, Long> userRoleDistribution,
        Map<String, Long> accountStatusDistribution
) {
}
