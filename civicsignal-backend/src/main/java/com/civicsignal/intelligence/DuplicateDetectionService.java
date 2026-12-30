
package com.civicsignal.intelligence;

import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.IssueReportStatus;
import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.intelligence.dto.DuplicateDetectionResponse;
import com.civicsignal.issue.CivicIssue;
import com.civicsignal.issue.CivicIssueRepository;
import com.civicsignal.report.IssueReport;
import com.civicsignal.report.IssueReportService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Finds possible duplicate civic issues using category,
 * geographic proximity and text similarity.
 *
 * Suggestions are created for human review. This service
 * never merges reports or civic issues automatically.
 */
@Service
@Transactional
public class DuplicateDetectionService {

    private static final int MAX_CANDIDATES_TO_CHECK = 100;

    private static final double MAX_DISTANCE_METERS = 500.0;

    private static final double MINIMUM_MATCH_SCORE = 0.45;

    private static final double LOCATION_WEIGHT = 0.50;
    private static final double DESCRIPTION_WEIGHT = 0.35;
    private static final double LOCATION_TEXT_WEIGHT = 0.15;

    private final IssueReportService issueReportService;
    private final CivicIssueRepository civicIssueRepository;
    private final DuplicateSuggestionRepository suggestionRepository;
    private final DuplicateSuggestionService suggestionService;

    public DuplicateDetectionService(
            IssueReportService issueReportService,
            CivicIssueRepository civicIssueRepository,
            DuplicateSuggestionRepository suggestionRepository,
            DuplicateSuggestionService suggestionService
    ) {
        this.issueReportService = issueReportService;
        this.civicIssueRepository = civicIssueRepository;
        this.suggestionRepository = suggestionRepository;
        this.suggestionService = suggestionService;
    }

    /**
     * Checks an authorized report against existing issues
     * in the same category and creates qualifying suggestions.
     */
    public DuplicateDetectionResponse detectDuplicates(
            UUID reportId,
            UUID actorId
    ) {
        if (reportId == null || actorId == null) {
            throw new BusinessRuleViolationException(
                    "Report ID and actor ID must not be null"
            );
        }

        IssueReport report = issueReportService.findAuthorizedById(
                reportId,
                actorId
        );

        if (report.getStatus() == IssueReportStatus.LINKED
                || report.getCivicIssue() != null) {
            throw new BusinessRuleViolationException(
                    "Duplicate detection is only available for reports "
                            + "that are not already linked to a civic issue"
            );
        }

        List<CivicIssue> possibleIssues =
                civicIssueRepository.findByCategoryId(
                        report.getCategory().getId(),
                        PageRequest.of(0, MAX_CANDIDATES_TO_CHECK)
                ).getContent();

        List<DuplicateDetectionResponse.Candidate> matches =
                new ArrayList<>();

        for (CivicIssue issue : possibleIssues) {

            if (!isEligibleCandidate(issue)) {
                continue;
            }

            double distance = calculateDistanceInMeters(
                    report.getLatitude().doubleValue(),
                    report.getLongitude().doubleValue(),
                    issue.getLatitude().doubleValue(),
                    issue.getLongitude().doubleValue()
            );

            if (distance > MAX_DISTANCE_METERS) {
                continue;
            }

            BigDecimal descriptionSimilarity =
                    calculateTextSimilarity(
                            report.getDescription(),
                            issue.getDescription()
                    );

            BigDecimal locationSimilarity =
                    calculateTextSimilarity(
                            report.getLocationDescription(),
                            issue.getLocationDescription()
                    );

            double proximityScore =
                    1.0 - (distance / MAX_DISTANCE_METERS);

            double totalScore =
                    (proximityScore * LOCATION_WEIGHT)
                            + (descriptionSimilarity.doubleValue()
                            * DESCRIPTION_WEIGHT)
                            + (locationSimilarity.doubleValue()
                            * LOCATION_TEXT_WEIGHT);

            BigDecimal similarityScore = BigDecimal.valueOf(totalScore)
                    .setScale(4, RoundingMode.HALF_UP);

            if (similarityScore.doubleValue() < MINIMUM_MATCH_SCORE) {
                continue;
            }

            // Do not create a second suggestion for the same report and issue.
            if (suggestionRepository.existsBySourceReportIdAndSuggestedIssueId(
                    report.getId(),
                    issue.getId()
            )) {
                continue;
            }

            DuplicateSuggestion suggestion =
                    suggestionService.createSuggestion(
                            report.getId(),
                            issue.getId(),
                            similarityScore,
                            Instant.now()
                    );

            matches.add(
                    new DuplicateDetectionResponse.Candidate(
                            suggestion.getId(),
                            issue.getId(),
                            issue.getIssueCode(),
                            issue.getTitle(),
                            similarityScore,
                            roundDistance(distance),
                            descriptionSimilarity,
                            locationSimilarity
                    )
            );
        }

        return new DuplicateDetectionResponse(
                report.getId(),
                matches.size(),
                List.copyOf(matches),
                Instant.now()
        );
    }

    private boolean isEligibleCandidate(CivicIssue issue) {
        return issue.getStatus() != CivicIssueStatus.RESOLVED
                && issue.getStatus() != CivicIssueStatus.REJECTED;
    }

    /**
     * Calculates the Jaccard similarity of normalized word sets.
     * Returns a value between 0.0 and 1.0.
     */
    private BigDecimal calculateTextSimilarity(
            String firstText,
            String secondText
    ) {
        Set<String> firstWords = extractWords(firstText);
        Set<String> secondWords = extractWords(secondText);

        if (firstWords.isEmpty() || secondWords.isEmpty()) {
            return BigDecimal.ZERO.setScale(4);
        }

        Set<String> intersection = new HashSet<>(firstWords);
        intersection.retainAll(secondWords);

        Set<String> union = new HashSet<>(firstWords);
        union.addAll(secondWords);

        return BigDecimal.valueOf(
                (double) intersection.size() / union.size()
        ).setScale(4, RoundingMode.HALF_UP);
    }

    private Set<String> extractWords(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }

        return Arrays.stream(
                        text.toLowerCase(Locale.ROOT)
                                .replaceAll("[^a-z0-9\\s]", " ")
                                .trim()
                                .split("\\s+")
                )
                .filter(word -> word.length() > 2)
                .collect(Collectors.toSet());
    }

    /**
     * Haversine formula calculates the distance between
     * two latitude/longitude coordinates.
     */
    private double calculateDistanceInMeters(
            double latitude1,
            double longitude1,
            double latitude2,
            double longitude2
    ) {
        final double earthRadiusMeters = 6_371_000.0;

        double latDistance = Math.toRadians(latitude2 - latitude1);
        double lonDistance = Math.toRadians(longitude2 - longitude1);

        double a = Math.sin(latDistance / 2)
                * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(latitude1))
                * Math.cos(Math.toRadians(latitude2))
                * Math.sin(lonDistance / 2)
                * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(
                Math.sqrt(a),
                Math.sqrt(1 - a)
        );

        return earthRadiusMeters * c;
    }

    private double roundDistance(double distance) {
        return Math.round(distance * 100.0) / 100.0;
    }
}
