
package com.civicsignal.intelligence.dto;

import com.civicsignal.common.enums.DuplicateSuggestionStatus;
import com.civicsignal.intelligence.DuplicateSuggestion;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DuplicateSuggestionResponse(
        UUID id,
        UUID sourceReportId,
        UUID suggestedIssueId,
        BigDecimal similarityScore,
        DuplicateSuggestionStatus status,
        Instant createdAt,
        Instant reviewedAt,
        UUID reviewedById
) {

    public static DuplicateSuggestionResponse from(
            DuplicateSuggestion suggestion) {

        return new DuplicateSuggestionResponse(
                suggestion.getId(),
                suggestion.getSourceReport().getId(),
                suggestion.getSuggestedIssue().getId(),
                suggestion.getSimilarityScore(),
                suggestion.getStatus(),
                suggestion.getCreatedAt(),
                suggestion.getReviewedAt(),
                suggestion.getReviewedBy() != null
                        ? suggestion.getReviewedBy().getId()
                        : null
        );
    }
}

