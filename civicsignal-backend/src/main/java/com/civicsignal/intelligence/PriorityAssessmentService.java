
package com.civicsignal.intelligence;

import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.IssuePriority;
import com.civicsignal.intelligence.dto.PriorityAssessmentResponse;
import com.civicsignal.issue.CivicIssue;
import com.civicsignal.issue.CivicIssueService;
import com.civicsignal.report.IssueReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Calculates an explainable priority recommendation using existing
 * civic issue and citizen report information.
 *
 * This service does not automatically update the stored issue priority.
 */
@Service
@Transactional(readOnly = true)
public class PriorityAssessmentService {

    private static final List<String> SENSITIVE_LOCATION_KEYWORDS = List.of(
            "school",
            "college",
            "hospital",
            "clinic",
            "health centre",
            "health center",
            "emergency",
            "bus station",
            "bus stop",
            "railway station"
    );

    private final CivicIssueService civicIssueService;
    private final IssueReportRepository issueReportRepository;

    public PriorityAssessmentService(
            CivicIssueService civicIssueService,
            IssueReportRepository issueReportRepository
    ) {
        this.civicIssueService = civicIssueService;
        this.issueReportRepository = issueReportRepository;
    }

    public PriorityAssessmentResponse assessPriority(
            UUID civicIssueId,
            UUID actorId
    ) {
        CivicIssue issue = civicIssueService.findAuthorizedById(
                civicIssueId,
                actorId
        );

        Instant assessedAt = Instant.now();

        long linkedReportCount =
                issueReportRepository.countByCivicIssueId(issue.getId());

        long unresolvedDays = calculateUnresolvedDays(issue, assessedAt);

        int categoryPoints = calculateCategoryImpact(issue);
        int reportPoints = calculateReportVolume(linkedReportCount);
        int locationPoints = calculateSensitiveLocationImpact(issue);
        int agePoints = calculateUnresolvedAge(unresolvedDays);

        int totalScore = categoryPoints
                + reportPoints
                + locationPoints
                + agePoints;

        IssuePriority recommendedPriority =
                determinePriority(totalScore);

        List<String> reasons = new ArrayList<>();

        reasons.add(
                "Category impact contributed " + categoryPoints + " points."
        );

        reasons.add(
                linkedReportCount + " linked citizen report(s) contributed "
                        + reportPoints + " points."
        );

        reasons.add(
                "Sensitive location indicators contributed "
                        + locationPoints + " points."
        );

        reasons.add(
                unresolvedDays + " unresolved day(s) contributed "
                        + agePoints + " points."
        );

        return new PriorityAssessmentResponse(
                issue.getId(),
                issue.getIssueCode(),
                totalScore,
                recommendedPriority,
                linkedReportCount,
                unresolvedDays,
                categoryPoints,
                reportPoints,
                locationPoints,
                agePoints,
                List.copyOf(reasons),
                assessedAt
        );
    }

    private int calculateCategoryImpact(CivicIssue issue) {
        String categoryCode = issue.getCategory()
                .getCode()
                .toUpperCase(Locale.ROOT);

        return switch (categoryCode) {
            case "SEWAGE_OVERFLOW", "WATER_LEAKAGE" -> 25;

            case "DRAINAGE_BLOCKAGE", "POTHOLE" -> 20;

            case "GARBAGE_ACCUMULATION" -> 15;

            case "DAMAGED_STREETLIGHT",
                 "PUBLIC_PROPERTY_DAMAGE" -> 12;

            default -> 8;
        };
    }

    private int calculateReportVolume(long reportCount) {
        if (reportCount >= 10) {
            return 25;
        }
        if (reportCount >= 5) {
            return 18;
        }
        if (reportCount >= 2) {
            return 10;
        }
        if (reportCount == 1) {
            return 5;
        }
        return 0;
    }

    private int calculateSensitiveLocationImpact(CivicIssue issue) {
        String searchableText = (
                issue.getLocationDescription() + " "
                        + issue.getDescription()
        ).toLowerCase(Locale.ROOT);

        boolean sensitiveLocation = SENSITIVE_LOCATION_KEYWORDS.stream()
                .anyMatch(searchableText::contains);

        return sensitiveLocation ? 20 : 0;
    }

    private long calculateUnresolvedDays(
            CivicIssue issue,
            Instant assessedAt
    ) {
        if (issue.getStatus() == CivicIssueStatus.RESOLVED
                || issue.getStatus() == CivicIssueStatus.REJECTED) {
            return 0;
        }

        if (issue.getCreatedAt() == null
                || issue.getCreatedAt().isAfter(assessedAt)) {
            return 0;
        }

        return Duration.between(
                issue.getCreatedAt(),
                assessedAt
        ).toDays();
    }

    private int calculateUnresolvedAge(long unresolvedDays) {
        if (unresolvedDays >= 14) {
            return 20;
        }
        if (unresolvedDays >= 7) {
            return 15;
        }
        if (unresolvedDays >= 3) {
            return 10;
        }
        if (unresolvedDays >= 1) {
            return 5;
        }
        return 0;
    }

    private IssuePriority determinePriority(int score) {
        if (score >= 70) {
            return IssuePriority.CRITICAL;
        }
        if (score >= 50) {
            return IssuePriority.HIGH;
        }
        if (score >= 30) {
            return IssuePriority.MEDIUM;
        }
        return IssuePriority.LOW;
    }
}

