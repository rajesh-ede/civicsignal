package com.civicsignal.issue;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.IssuePriority;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.InvalidOperationException;
import com.civicsignal.common.exception.ResourceAlreadyExistsException;
import com.civicsignal.common.exception.ResourceNotFoundException;
import com.civicsignal.department.Department;
import com.civicsignal.department.DepartmentMembership;
import com.civicsignal.department.DepartmentMembershipRepository;
import com.civicsignal.department.DepartmentRepository;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Application service encapsulating lifecycle, routing, and audit rules for {@link CivicIssue}.
 *
 * <p>Direct transitions to {@link CivicIssueStatus#RESOLVED} are blocked here; an issue
 * can become {@code RESOLVED} only when an authorized officer approves a submitted resolution
 * via {@code ResolutionService}.</p>
 */
@Service
@Transactional(readOnly = true)
public class CivicIssueService {

    private final CivicIssueRepository issueRepository;
    private final IssueCategoryRepository categoryRepository;
    private final DepartmentRepository departmentRepository;
    private final DepartmentMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final IssueHistoryService historyService;

    public CivicIssueService(
            CivicIssueRepository issueRepository,
            IssueCategoryRepository categoryRepository,
            DepartmentRepository departmentRepository,
            DepartmentMembershipRepository membershipRepository,
            UserRepository userRepository,
            IssueHistoryService historyService
    ) {
        this.issueRepository = issueRepository;
        this.categoryRepository = categoryRepository;
        this.departmentRepository = departmentRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.historyService = historyService;
    }

    @Transactional
    public CivicIssue createIssue(
            String issueCode,
            String title,
            String description,
            UUID categoryId,
            UUID departmentId,
            BigDecimal latitude,
            BigDecimal longitude,
            String locationDescription,
            IssuePriority priority,
            UUID actorId
    ) {
        if (issueCode == null || issueCode.trim().isEmpty()) {
            throw new BusinessRuleViolationException("Issue code must not be blank");
        }
        String normalizedCode = issueCode.trim().toUpperCase(Locale.ROOT);
        if (issueRepository.existsByIssueCodeIgnoreCase(normalizedCode)) {
            throw new ResourceAlreadyExistsException(
                    "A civic issue with code '" + normalizedCode + "' already exists"
            );
        }
        if (categoryId == null) {
            throw new BusinessRuleViolationException("Category ID must not be null");
        }
        IssueCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Issue category not found with id: " + categoryId
                ));
        if (!category.isActive()) {
            throw new InvalidOperationException("Cannot create a civic issue with an inactive category");
        }

        Department department = null;
        if (departmentId != null) {
            department = departmentRepository.findById(departmentId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Department not found with id: " + departmentId
                    ));
            if (!department.isActive()) {
                throw new InvalidOperationException("Cannot assign a civic issue to an inactive department");
            }
        }

        User actor = actorId != null ? loadActiveUser(actorId) : null;
        CivicIssue issue;
        try {
            issue = new CivicIssue(
                    normalizedCode,
                    title,
                    description,
                    category,
                    department,
                    latitude,
                    longitude,
                    locationDescription,
                    priority
            );
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new BusinessRuleViolationException(ex.getMessage());
        }

        CivicIssue saved;
        try {
            saved = issueRepository.saveAndFlush(issue);
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceAlreadyExistsException(
                    "A civic issue with code '" + normalizedCode + "' already exists", ex
            );
        }

        historyService.recordEvent(
                saved,
                actor,
                null,
                saved.getStatus(),
                "Civic issue created with code " + saved.getIssueCode(),
                saved.getCreatedAt()
        );
        return saved;
    }

    public CivicIssue findById(UUID issueId) {
        if (issueId == null) {
            throw new BusinessRuleViolationException("CivicIssue ID must not be null");
        }
        return issueRepository.findById(issueId)
                .orElseThrow(() -> new ResourceNotFoundException("CivicIssue not found with id: " + issueId));
    }

    public CivicIssue findByIssueCode(String issueCode) {
        if (issueCode == null || issueCode.trim().isEmpty()) {
            throw new BusinessRuleViolationException("Issue code must not be blank");
        }
        String normalized = issueCode.trim().toUpperCase(Locale.ROOT);
        return issueRepository.findByIssueCodeIgnoreCase(normalized)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "CivicIssue not found with code: " + normalized
                ));
    }

    public CivicIssue findAuthorizedById(UUID issueId, UUID actorId) {
        CivicIssue issue = findById(issueId);
        User actor = loadActiveUser(actorId);
        requireIssueManager(actor, issue);
        return issue;
    }

    public CivicIssue findAuthorizedByIssueCode(String issueCode, UUID actorId) {
        CivicIssue issue = findByIssueCode(issueCode);
        User actor = loadActiveUser(actorId);
        requireIssueManager(actor, issue);
        return issue;
    }

    public Page<CivicIssue> findAuthorizedIssues(
            CivicIssueStatus status,
            IssuePriority priority,
            UUID categoryId,
            UUID departmentId,
            Instant createdFrom,
            Instant createdTo,
            UUID actorId,
            Pageable pageable
    ) {
        if (createdFrom != null && createdTo != null && createdTo.isBefore(createdFrom)) {
            throw new BusinessRuleViolationException("createdTo cannot be earlier than createdFrom");
        }
        User actor = loadActiveUser(actorId);
        List<UUID> scopedDepartmentIds = null;

        if (actor.getRole() == UserRole.DEPARTMENT_OFFICER) {
            scopedDepartmentIds = membershipRepository.findByUserIdAndActiveTrue(actor.getId()).stream()
                    .map(DepartmentMembership::getDepartment)
                    .map(Department::getId)
                    .toList();
            if (scopedDepartmentIds.isEmpty()) {
                return Page.empty(pageable);
            }
            if (departmentId != null && !scopedDepartmentIds.contains(departmentId)) {
                throw new AccessDeniedException("Officer does not belong to the requested department");
            }
        } else if (actor.getRole() != UserRole.ADMIN) {
            throw new AccessDeniedException("Only ADMIN or DEPARTMENT_OFFICER may list civic issues");
        }

        final List<UUID> officerDeptIds = scopedDepartmentIds;
        Specification<CivicIssue> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("department").get("id"), departmentId));
            } else if (officerDeptIds != null) {
                predicates.add(root.get("department").get("id").in(officerDeptIds));
            }
            if (createdFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), createdFrom));
            }
            if (createdTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), createdTo));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return issueRepository.findAll(spec, pageable);
    }

public Page<CivicIssue> findAuthorizedMapIssues(
        BigDecimal minLatitude,
        BigDecimal maxLatitude,
        BigDecimal minLongitude,
        BigDecimal maxLongitude,
        CivicIssueStatus status,
        IssuePriority priority,
        UUID departmentId,
        UUID actorId,
        Pageable pageable
) {
    if (minLatitude == null || maxLatitude == null
            || minLongitude == null || maxLongitude == null) {
        throw new BusinessRuleViolationException(
                "All map boundary coordinates are required"
        );
    }

    if (minLatitude.compareTo(BigDecimal.valueOf(-90)) < 0
            || maxLatitude.compareTo(BigDecimal.valueOf(90)) > 0
            || minLatitude.compareTo(maxLatitude) > 0) {
        throw new BusinessRuleViolationException(
                "Invalid latitude boundaries"
        );
    }

    if (minLongitude.compareTo(BigDecimal.valueOf(-180)) < 0
            || maxLongitude.compareTo(BigDecimal.valueOf(180)) > 0
            || minLongitude.compareTo(maxLongitude) > 0) {
        throw new BusinessRuleViolationException(
                "Invalid longitude boundaries"
        );
    }

    User actor = loadActiveUser(actorId);

    List<UUID> scopedDepartmentIds = null;

    if (actor.getRole() == UserRole.DEPARTMENT_OFFICER) {
        scopedDepartmentIds = membershipRepository
                .findByUserIdAndActiveTrue(actor.getId())
                .stream()
                .map(DepartmentMembership::getDepartment)
                .map(Department::getId)
                .toList();

        if (scopedDepartmentIds.isEmpty()) {
            return Page.empty(pageable);
        }

        if (departmentId != null
                && !scopedDepartmentIds.contains(departmentId)) {
            throw new AccessDeniedException(
                    "Officer does not belong to the requested department"
            );
        }
    } else if (actor.getRole() != UserRole.ADMIN) {
        throw new AccessDeniedException(
                "Only ADMIN or DEPARTMENT_OFFICER may view the issue map"
        );
    }

    final List<UUID> officerDepartmentIds = scopedDepartmentIds;

    Specification<CivicIssue> specification = (root, query, cb) -> {
        List<Predicate> predicates = new ArrayList<>();

        predicates.add(
                cb.between(root.get("latitude"), minLatitude, maxLatitude)
        );

        predicates.add(
                cb.between(root.get("longitude"), minLongitude, maxLongitude)
        );

        if (status != null) {
            predicates.add(cb.equal(root.get("status"), status));
        }

        if (priority != null) {
            predicates.add(cb.equal(root.get("priority"), priority));
        }

        if (departmentId != null) {
            predicates.add(
                    cb.equal(root.get("department").get("id"), departmentId)
            );
        } else if (officerDepartmentIds != null) {
            predicates.add(
                    root.get("department").get("id").in(officerDepartmentIds)
            );
        }

        return cb.and(predicates.toArray(Predicate[]::new));
    };

    return issueRepository.findAll(specification, pageable);
}


    public Page<CivicIssue> findIssues(
            CivicIssueStatus status,
            IssuePriority priority,
            UUID categoryId,
            UUID departmentId,
            Pageable pageable
    ) {
        if (departmentId != null && status != null) {
            return issueRepository.findByDepartmentIdAndStatus(departmentId, status, pageable);
        }
        if (departmentId != null) {
            return issueRepository.findByDepartmentId(departmentId, pageable);
        }
        if (categoryId != null && status != null) {
            return issueRepository.findByCategoryIdAndStatus(categoryId, status, pageable);
        }
        if (categoryId != null) {
            return issueRepository.findByCategoryId(categoryId, pageable);
        }
        if (status != null && priority != null) {
            return issueRepository.findByStatusAndPriority(status, priority, pageable);
        }
        if (status != null) {
            return issueRepository.findByStatus(status, pageable);
        }
        if (priority != null) {
            return issueRepository.findByPriority(priority, pageable);
        }
        return issueRepository.findAll(pageable);
    }

    @Transactional
    public CivicIssue updateDetails(
            UUID issueId,
            String title,
            String description,
            String locationDescription,
            UUID actorId
    ) {
        CivicIssue issue = findById(issueId);
        User actor = loadActiveUser(actorId);
        requireIssueManager(actor, issue);

        if (issue.getStatus() == CivicIssueStatus.RESOLVED || issue.getStatus() == CivicIssueStatus.REJECTED) {
            throw new InvalidOperationException(
                    "Cannot edit details of a civic issue in status " + issue.getStatus()
            );
        }

        try {
            issue.updateDetails(title, description, locationDescription);
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleViolationException(ex.getMessage());
        }
        return issueRepository.saveAndFlush(issue);
    }

    @Transactional
    public CivicIssue assignDepartment(UUID issueId, UUID departmentId, UUID actorId) {
        if (departmentId == null) {
            throw new BusinessRuleViolationException("Department ID must not be null");
        }
        CivicIssue issue = findById(issueId);
        User actor = loadActiveUser(actorId);
        if (actor.getRole() != UserRole.ADMIN) {
            requireIssueManager(actor, issue);
        }

        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department not found with id: " + departmentId
                ));
        if (!department.isActive()) {
            throw new InvalidOperationException("Cannot route a civic issue to an inactive department");
        }

        issue.assignDepartment(department);
        CivicIssue saved = issueRepository.saveAndFlush(issue);

        historyService.recordEvent(
                saved,
                actor,
                saved.getStatus(),
                saved.getStatus(),
                "Routed to department " + department.getCode(),
                Instant.now()
        );
        return saved;
    }

    @Transactional
    public CivicIssue changePriority(UUID issueId, IssuePriority newPriority, UUID actorId) {
        if (newPriority == null) {
            throw new BusinessRuleViolationException("New priority must not be null");
        }
        CivicIssue issue = findById(issueId);
        User actor = loadActiveUser(actorId);
        requireIssueManager(actor, issue);

        IssuePriority previousPriority = issue.getPriority();
        if (previousPriority == newPriority) {
            return issue;
        }
        issue.updatePriority(newPriority);
        CivicIssue saved = issueRepository.saveAndFlush(issue);

        historyService.recordEvent(
                saved,
                actor,
                saved.getStatus(),
                saved.getStatus(),
                "Priority changed from " + previousPriority + " to " + newPriority,
                Instant.now()
        );
        return saved;
    }

    @Transactional
    public CivicIssue transitionStatus(
            UUID issueId,
            CivicIssueStatus targetStatus,
            UUID actorId,
            String reason
    ) {
        if (targetStatus == null) {
            throw new BusinessRuleViolationException("Target status must not be null");
        }
        if (targetStatus == CivicIssueStatus.RESOLVED) {
            throw new InvalidOperationException(
                    "An issue can only be marked RESOLVED through approved resolution review"
            );
        }

        CivicIssue issue = findById(issueId);
        User actor = loadActiveUser(actorId);
        requireIssueManager(actor, issue);

        CivicIssueStatus previousStatus = issue.getStatus();
        Instant now = Instant.now();
        try {
            issue.transitionStatus(targetStatus, now);
        } catch (IllegalStateException ex) {
            throw new InvalidOperationException(ex.getMessage());
        }

        CivicIssue saved = issueRepository.saveAndFlush(issue);
        String action = (reason != null && !reason.trim().isEmpty())
                ? reason.trim()
                : "Status changed from " + previousStatus + " to " + targetStatus;

        historyService.recordEvent(saved, actor, previousStatus, targetStatus, action, now);
        return saved;
    }

    private User loadActiveUser(UUID userId) {
        if (userId == null) {
            throw new BusinessRuleViolationException("Actor user ID must not be null");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new AccessDeniedException("User account is not active");
        }
        return user;
    }

    private void requireIssueManager(User actor, CivicIssue issue) {
        if (actor.getRole() == UserRole.ADMIN) {
            return;
        }
        if (actor.getRole() != UserRole.DEPARTMENT_OFFICER) {
            throw new AccessDeniedException("Only ADMIN or an authorized DEPARTMENT_OFFICER may manage issues");
        }
        if (issue.getDepartment() == null) {
            throw new AccessDeniedException("Officer cannot manage an issue without an assigned department");
        }
        boolean belongsToDepartment = membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(
                actor.getId(), issue.getDepartment().getId()
        );
        if (!belongsToDepartment) {
            throw new AccessDeniedException("Officer does not belong to the issue's assigned department");
        }
    }
}
