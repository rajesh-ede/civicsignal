package com.civicsignal.issue;

import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.ResourceNotFoundException;
import com.civicsignal.user.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Append-only service for recording and querying {@link IssueHistory} audit events.
 * Past events cannot be modified or deleted through this service.
 */
@Service
@Transactional(readOnly = true)
public class IssueHistoryService {

    private final IssueHistoryRepository historyRepository;
    private final CivicIssueRepository civicIssueRepository;

    public IssueHistoryService(
            IssueHistoryRepository historyRepository,
            CivicIssueRepository civicIssueRepository
    ) {
        this.historyRepository = historyRepository;
        this.civicIssueRepository = civicIssueRepository;
    }

    @Transactional
    public IssueHistory recordEvent(
            CivicIssue civicIssue,
            User actor,
            CivicIssueStatus previousStatus,
            CivicIssueStatus newStatus,
            String action,
            Instant occurredAt
    ) {
        if (civicIssue == null) {
            throw new BusinessRuleViolationException("CivicIssue must not be null");
        }
        if (newStatus == null) {
            throw new BusinessRuleViolationException("newStatus must not be null");
        }
        if (action == null || action.trim().length() < 2 || action.trim().length() > 500) {
            throw new BusinessRuleViolationException(
                    "History action description must be between 2 and 500 characters"
            );
        }
        Instant timestamp = occurredAt != null ? occurredAt : Instant.now();
        IssueHistory entry = IssueHistory.record(
                civicIssue, actor, previousStatus, newStatus, action, timestamp
        );
        return historyRepository.saveAndFlush(entry);
    }

    public List<IssueHistory> findHistoryChronological(UUID civicIssueId) {
        requireIssueExists(civicIssueId);
        return historyRepository.findByCivicIssueIdOrderByOccurredAtAsc(civicIssueId);
    }

    public Page<IssueHistory> findHistoryNewestFirst(UUID civicIssueId, Pageable pageable) {
        requireIssueExists(civicIssueId);
        return historyRepository.findByCivicIssueIdOrderByOccurredAtDesc(civicIssueId, pageable);
    }

    private void requireIssueExists(UUID civicIssueId) {
        if (civicIssueId == null) {
            throw new BusinessRuleViolationException("CivicIssue ID must not be null");
        }
        if (!civicIssueRepository.existsById(civicIssueId)) {
            throw new ResourceNotFoundException("CivicIssue not found with id: " + civicIssueId);
        }
    }
}
