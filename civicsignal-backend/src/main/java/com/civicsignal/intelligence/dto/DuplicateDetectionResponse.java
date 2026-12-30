
package com.civicsignal.intelligence.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Result of checking an individual citizen report
 * against existing civic issues.
 */
public record DuplicateDetectionResponse(
        UUID sourceReportId,
        int candidatesFound,
        List<Candidate> candidates,
        Instant assessedAt
) {

    public record Candidate(
            UUID suggestionId,
            UUID civicIssueId,
            String issueCode,
            String title,
            BigDecimal similarityScore,
            double distanceInMeters,
            BigDecimal descriptionSimilarity,
            BigDecimal locationSimilarity
    ) {
    }
}

