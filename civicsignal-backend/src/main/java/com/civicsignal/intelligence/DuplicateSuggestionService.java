package com.civicsignal.intelligence;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.DuplicateSuggestionStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.InvalidOperationException;
import com.civicsignal.common.exception.ResourceAlreadyExistsException;
import com.civicsignal.common.exception.ResourceNotFoundException;
import com.civicsignal.department.DepartmentMembershipRepository;
import com.civicsignal.issue.CivicIssue;
import com.civicsignal.issue.CivicIssueRepository;
import com.civicsignal.report.IssueReport;
import com.civicsignal.report.IssueReportRepository;
import com.civicsignal.report.IssueReportService;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Application service managing {@link DuplicateSuggestion} records and review decisions.
 *
 * <p>Accepting a suggestion links the source {@link IssueReport} to the target
 * {@link CivicIssue} atomically without merging two issues or deleting the report.</p>
 */
@Service
@Transactional(readOnly = true)
public class DuplicateSuggestionService {

    private final DuplicateSuggestionRepository suggestionRepository;
    private final IssueReportRepository reportRepository;
    private final CivicIssueRepository civicIssueRepository;
    private final UserRepository userRepository;
    private final DepartmentMembershipRepository membershipRepository;
    private final IssueReportService reportService;

    public DuplicateSuggestionService(
            DuplicateSuggestionRepository suggestionRepository,
            IssueReportRepository reportRepository,
            CivicIssueRepository civicIssueRepository,
            UserRepository userRepository,
            DepartmentMembershipRepository membershipRepository,
            IssueReportService reportService
    ) {
        this.suggestionRepository = suggestionRepository;
        this.reportRepository = reportRepository;
        this.civicIssueRepository = civicIssueRepository;
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.reportService = reportService;
    }

    @Transactional
    public DuplicateSuggestion createSuggestion(
            UUID sourceReportId,
            UUID suggestedIssueId,
            BigDecimal similarityScore,
            Instant createdAt
    ) {
        if (sourceReportId == null) {
            throw new BusinessRuleViolationException("Source report ID must not be null");
        }
        if (suggestedIssueId == null) {
            throw new BusinessRuleViolationException("Suggested CivicIssue ID must not be null");
        }

        IssueReport sourceReport = reportRepository.findById(sourceReportId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "IssueReport not found with id: " + sourceReportId
                ));
        CivicIssue suggestedIssue = civicIssueRepository.findById(suggestedIssueId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "CivicIssue not found with id: " + suggestedIssueId
                ));

        if (suggestionRepository.existsBySourceReportIdAndSuggestedIssueId(sourceReportId, suggestedIssueId)) {
            throw new ResourceAlreadyExistsException(
                    "A duplicate suggestion already exists for this report and civic issue"
            );
        }

        Instant timestamp = createdAt != null ? createdAt : Instant.now();
        DuplicateSuggestion suggestion;
        try {
            suggestion = DuplicateSuggestion.create(sourceReport, suggestedIssue, similarityScore, timestamp);
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleViolationException(ex.getMessage());
        }

        try {
            return suggestionRepository.saveAndFlush(suggestion);
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceAlreadyExistsException(
                    "A duplicate suggestion already exists for this report and civic issue", ex
            );
        }
    }

    public List<DuplicateSuggestion> findByReport(UUID sourceReportId) {
        if (sourceReportId == null) {
            throw new BusinessRuleViolationException("Source report ID must not be null");
        }
        if (!reportRepository.existsById(sourceReportId)) {
            throw new ResourceNotFoundException("IssueReport not found with id: " + sourceReportId);
        }
        return suggestionRepository.findBySourceReportIdOrderByCreatedAtDesc(sourceReportId);
    }

    public List<DuplicateSuggestion> findByIssue(UUID suggestedIssueId) {
        if (suggestedIssueId == null) {
            throw new BusinessRuleViolationException("Suggested CivicIssue ID must not be null");
        }
        if (!civicIssueRepository.existsById(suggestedIssueId)) {
            throw new ResourceNotFoundException("CivicIssue not found with id: " + suggestedIssueId);
        }
        return suggestionRepository.findBySuggestedIssueIdOrderByCreatedAtDesc(suggestedIssueId);
    }

    public Page<DuplicateSuggestion> findPendingSuggestions(Pageable pageable) {
        return suggestionRepository.findByStatusOrderByCreatedAtDesc(
                DuplicateSuggestionStatus.PENDING, pageable
        );
    }

    @Transactional
    public DuplicateSuggestion acceptSuggestion(UUID suggestionId, UUID reviewerId, Instant reviewedAt) {
        DuplicateSuggestion suggestion = findById(suggestionId);
        User reviewer = loadActiveUser(reviewerId);
        requireAuthorizedReviewer(reviewer, suggestion.getSuggestedIssue());

        Instant timestamp = reviewedAt != null ? reviewedAt : Instant.now();
        try {
            suggestion.accept(reviewer, timestamp);
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleViolationException(ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new InvalidOperationException(ex.getMessage());
        }

        DuplicateSuggestion saved = suggestionRepository.saveAndFlush(suggestion);

        // Link the individual citizen report to the target CivicIssue atomically; preserves original report.
        reportService.linkReportToIssue(
                suggestion.getSourceReport().getId(),
                suggestion.getSuggestedIssue().getId(),
                reviewerId
        );
        return saved;
    }

    @Transactional
    public DuplicateSuggestion rejectSuggestion(UUID suggestionId, UUID reviewerId, Instant reviewedAt) {
        DuplicateSuggestion suggestion = findById(suggestionId);
        User reviewer = loadActiveUser(reviewerId);
        requireAuthorizedReviewer(reviewer, suggestion.getSuggestedIssue());

        Instant timestamp = reviewedAt != null ? reviewedAt : Instant.now();
        try {
            suggestion.reject(reviewer, timestamp);
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleViolationException(ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new InvalidOperationException(ex.getMessage());
        }
        return suggestionRepository.saveAndFlush(suggestion);
    }

    private DuplicateSuggestion findById(UUID suggestionId) {
        if (suggestionId == null) {
            throw new BusinessRuleViolationException("Suggestion ID must not be null");
        }
        return suggestionRepository.findById(suggestionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "DuplicateSuggestion not found with id: " + suggestionId
                ));
    }

    private User loadActiveUser(UUID userId) {
        if (userId == null) {
            throw new BusinessRuleViolationException("Reviewer user ID must not be null");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new AccessDeniedException("User account is not active");
        }
        return user;
    }

    private void requireAuthorizedReviewer(User reviewer, CivicIssue targetIssue) {
        if (reviewer.getRole() != UserRole.DEPARTMENT_OFFICER && reviewer.getRole() != UserRole.ADMIN) {
            throw new AccessDeniedException("Only DEPARTMENT_OFFICER or ADMIN may review duplicate suggestions");
        }
        if (reviewer.getRole() == UserRole.DEPARTMENT_OFFICER) {
            if (targetIssue.getDepartment() == null) {
                throw new AccessDeniedException(
                        "Officer cannot review a suggestion for an issue without an assigned department"
                );
            }
            boolean belongs = membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(
                    reviewer.getId(), targetIssue.getDepartment().getId()
            );
            if (!belongs) {
                throw new AccessDeniedException("Officer does not belong to the target issue's department");
            }
        }
    }
}
