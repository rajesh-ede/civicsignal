package com.civicsignal.issue;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Append-only Spring Data JPA repository for {@link IssueHistory} records.
 */
public interface IssueHistoryRepository extends JpaRepository<IssueHistory, UUID> {

    List<IssueHistory> findByCivicIssueIdOrderByOccurredAtAsc(UUID civicIssueId);

    List<IssueHistory> findByCivicIssueIdOrderByOccurredAtDesc(UUID civicIssueId);

    Page<IssueHistory> findByCivicIssueIdOrderByOccurredAtDesc(UUID civicIssueId, Pageable pageable);
}
