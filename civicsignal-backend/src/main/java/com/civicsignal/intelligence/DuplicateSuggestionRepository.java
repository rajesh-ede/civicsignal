package com.civicsignal.intelligence;

import com.civicsignal.common.enums.DuplicateSuggestionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link DuplicateSuggestion} entities.
 */
public interface DuplicateSuggestionRepository extends JpaRepository<DuplicateSuggestion, UUID> {

    List<DuplicateSuggestion> findBySourceReportIdOrderByCreatedAtDesc(UUID sourceReportId);

    List<DuplicateSuggestion> findBySuggestedIssueIdOrderByCreatedAtDesc(UUID suggestedIssueId);

    Page<DuplicateSuggestion> findByStatusOrderByCreatedAtDesc(DuplicateSuggestionStatus status, Pageable pageable);

    boolean existsBySourceReportIdAndSuggestedIssueId(UUID sourceReportId, UUID suggestedIssueId);

    Optional<DuplicateSuggestion> findBySourceReportIdAndSuggestedIssueId(UUID sourceReportId, UUID suggestedIssueId);
}
