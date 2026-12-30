package com.civicsignal.assignment;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.AssignmentStatus;
import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.InvalidOperationException;
import com.civicsignal.common.exception.ResourceNotFoundException;
import com.civicsignal.department.DepartmentMembershipRepository;
import com.civicsignal.issue.CivicIssue;
import com.civicsignal.issue.CivicIssueRepository;
import com.civicsignal.issue.IssueHistoryService;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.civicsignal.common.enums.NotificationType;
import com.civicsignal.notification.NotificationService;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Application service managing work {@link Assignment} lifecycles.
 *
 * <p>Requires the assigning actor to be an active {@code DEPARTMENT_OFFICER} and the target
 * assignee to be an active {@code FIELD_WORKER}, both holding active memberships in the
 * issue's assigned department. Historical assignments are always preserved.</p>
 */
@Service
@Transactional(readOnly = true)
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final CivicIssueRepository civicIssueRepository;
    private final UserRepository userRepository;
    private final DepartmentMembershipRepository membershipRepository;
    private final IssueHistoryService historyService;
    private final NotificationService notificationService;

 public AssignmentService(
        AssignmentRepository assignmentRepository,
        CivicIssueRepository civicIssueRepository,
        UserRepository userRepository,
        DepartmentMembershipRepository membershipRepository,
        IssueHistoryService historyService,
        NotificationService notificationService
) {
    this.assignmentRepository = assignmentRepository;
    this.civicIssueRepository = civicIssueRepository;
    this.userRepository = userRepository;
    this.membershipRepository = membershipRepository;
    this.historyService = historyService;
    this.notificationService = notificationService;
}

    @Transactional
    public Assignment assignIssue(
            UUID civicIssueId,
            UUID fieldWorkerId,
            UUID assigningOfficerId,
            Instant assignedAt,
            String notes
    ) {
        if (civicIssueId == null) {
            throw new BusinessRuleViolationException("CivicIssue ID must not be null");
        }
        CivicIssue issue = civicIssueRepository.findById(civicIssueId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "CivicIssue not found with id: " + civicIssueId
                ));
        if (issue.getDepartment() == null) {
            throw new InvalidOperationException("Cannot assign a civic issue that has no assigned department");
        }
        if (issue.getStatus() == CivicIssueStatus.RESOLVED || issue.getStatus() == CivicIssueStatus.REJECTED) {
            throw new InvalidOperationException(
                    "Cannot assign a civic issue in status " + issue.getStatus()
            );
        }

        User officer = loadActiveUser(assigningOfficerId);
        UUID departmentId = issue.getDepartment().getId();
        if (officer.getRole() != UserRole.ADMIN && officer.getRole() != UserRole.DEPARTMENT_OFFICER) {
            throw new AccessDeniedException("Only an ADMIN or DEPARTMENT_OFFICER may assign civic issues to field workers");
        }
        if (officer.getRole() == UserRole.DEPARTMENT_OFFICER
                && !membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(officer.getId(), departmentId)) {
            throw new AccessDeniedException("Officer does not hold an active membership in the issue's department");
        }

        User worker = loadActiveUser(fieldWorkerId);
        if (worker.getRole() != UserRole.FIELD_WORKER) {
            throw new BusinessRuleViolationException("Only FIELD_WORKER accounts may receive assignments");
        }
        if (!membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(worker.getId(), departmentId)) {
            throw new BusinessRuleViolationException(
                    "Field worker does not hold an active membership in the issue's department"
            );
        }

        Instant timestamp = assignedAt != null ? assignedAt : Instant.now();
        Assignment assignment = Assignment.create(issue, worker, officer, timestamp, notes);
        Assignment saved = assignmentRepository.saveAndFlush(assignment);

        notificationService.createNotification(
        worker.getId(),
        NotificationType.ISSUE_ASSIGNED,
        "New Civic Issue Assigned",
        "You have been assigned civic issue "
                + issue.getIssueCode()
                + ": "
                + issue.getTitle(),
        "ASSIGNMENT",
        saved.getId()
);
        CivicIssueStatus previousStatus = issue.getStatus();
        if (previousStatus != CivicIssueStatus.ASSIGNED && previousStatus.canTransitionTo(CivicIssueStatus.ASSIGNED)) {
            issue.transitionStatus(CivicIssueStatus.ASSIGNED, timestamp);
            civicIssueRepository.saveAndFlush(issue);
        }

        historyService.recordEvent(
                issue,
                officer,
                previousStatus,
                issue.getStatus(),
                "Assigned to field worker " + worker.getId(),
                timestamp
        );

        return saved;
    }

    public Assignment findById(UUID assignmentId) {
        if (assignmentId == null) {
            throw new BusinessRuleViolationException("Assignment ID must not be null");
        }
        return assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found with id: " + assignmentId));
    }

    public List<Assignment> findByIssue(UUID civicIssueId) {
        if (civicIssueId == null) {
            throw new BusinessRuleViolationException("CivicIssue ID must not be null");
        }
        if (!civicIssueRepository.existsById(civicIssueId)) {
            throw new ResourceNotFoundException("CivicIssue not found with id: " + civicIssueId);
        }
        return assignmentRepository.findByCivicIssueIdOrderByAssignedAtDesc(civicIssueId);
    }

    public Page<Assignment> findByWorker(UUID workerId, Pageable pageable) {
        return findByWorker(workerId, null, pageable);
    }
    
/**
 * Retrieves only historical assignments for a field worker.
 *
 * <p>When no status is supplied, both COMPLETED and CANCELLED
 * assignments are returned.</p>
 */
public Page<Assignment> findWorkHistoryByWorker(
        UUID workerId,
        AssignmentStatus status,
        Pageable pageable) {

    if (workerId == null) {
        throw new BusinessRuleViolationException(
                "Field worker ID must not be null");
    }

    if (!userRepository.existsById(workerId)) {
        throw new ResourceNotFoundException(
                "User not found with id: " + workerId);
    }

    if (status != null) {
        if (status != AssignmentStatus.COMPLETED
                && status != AssignmentStatus.CANCELLED) {
            throw new BusinessRuleViolationException(
                    "Work history supports only COMPLETED and CANCELLED assignments");
        }

        return assignmentRepository
                .findByFieldWorkerIdAndStatusOrderByAssignedAtDesc(
                        workerId, status, pageable);
    }

    return assignmentRepository
            .findByFieldWorkerIdAndStatusInOrderByAssignedAtDesc(
                    workerId,
                    List.of(
                            AssignmentStatus.COMPLETED,
                            AssignmentStatus.CANCELLED
                    ),
                    pageable
            );
}

    public Page<Assignment> findByWorker(
        UUID workerId,
        AssignmentStatus status,
        Pageable pageable) {

    if (workerId == null) {
        throw new BusinessRuleViolationException(
                "Field worker ID must not be null");
    }

    if (!userRepository.existsById(workerId)) {
        throw new ResourceNotFoundException(
                "User not found with id: " + workerId);
    }

    if (status != null) {
        return assignmentRepository
                .findByFieldWorkerIdAndStatusOrderByAssignedAtDesc(
                        workerId, status, pageable);
    }

        return assignmentRepository.findByFieldWorkerIdOrderByAssignedAtDesc(workerId, pageable);
}

    public Page<Assignment> findAuthorizedByIssue(UUID civicIssueId, UUID actorId, Pageable pageable) {
        if (civicIssueId == null) {
            throw new BusinessRuleViolationException("CivicIssue ID must not be null");
        }
        CivicIssue issue = civicIssueRepository.findById(civicIssueId)
                .orElseThrow(() -> new ResourceNotFoundException("CivicIssue not found with id: " + civicIssueId));
        User actor = loadActiveUser(actorId);
        requireAuthorizedOfficerOrAdmin(actor, issue);
        return assignmentRepository.findByCivicIssueIdOrderByAssignedAtDesc(civicIssueId, pageable);
    }

    public Assignment findAuthorizedById(UUID assignmentId, UUID actorId) {
        Assignment assignment = findById(assignmentId);
        User actor = loadActiveUser(actorId);
        requireAssignedWorkerOrAuthorizedOfficer(actor, assignment);
        return assignment;
    }

    @Transactional
    public Assignment acceptAssignment(UUID assignmentId, UUID workerId) {
        Assignment assignment = findById(assignmentId);
        User worker = loadActiveUser(workerId);
        requireAssignedWorker(worker, assignment);

        try {
            assignment.accept();
        } catch (IllegalStateException ex) {
            throw new InvalidOperationException(ex.getMessage());
        }
        // return assignmentRepository.saveAndFlush(assignment);
        Assignment saved = assignmentRepository.saveAndFlush(assignment);

notificationService.createNotification(
        saved.getAssignedBy().getId(),
        NotificationType.ASSIGNMENT_STATUS_CHANGED,
        "Assignment Accepted",
        "Field worker "
                + saved.getFieldWorker().getFullName()
                + " accepted assignment for civic issue "
                + saved.getCivicIssue().getIssueCode() + ".",
        "ASSIGNMENT",
        saved.getId()
);

return saved;
    }

    @Transactional
    public Assignment startAssignment(UUID assignmentId, UUID workerId, Instant startedAt) {
        Assignment assignment = findById(assignmentId);
        User worker = loadActiveUser(workerId);
        requireAssignedWorker(worker, assignment);

        Instant timestamp = startedAt != null ? startedAt : Instant.now();
        try {
            assignment.start(timestamp);
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleViolationException(ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new InvalidOperationException(ex.getMessage());
        }
        Assignment saved = assignmentRepository.saveAndFlush(assignment);

        CivicIssue issue = assignment.getCivicIssue();
        CivicIssueStatus previousStatus = issue.getStatus();
        if (previousStatus.canTransitionTo(CivicIssueStatus.IN_PROGRESS)) {
            issue.transitionStatus(CivicIssueStatus.IN_PROGRESS, timestamp);
            civicIssueRepository.saveAndFlush(issue);
        }

        historyService.recordEvent(
                issue,
                worker,
                previousStatus,
                issue.getStatus(),
                "Work started for assignment " + saved.getId(),
                timestamp
        );
        notificationService.createNotification(
        saved.getAssignedBy().getId(),
        NotificationType.ASSIGNMENT_STATUS_CHANGED,
        "Assignment Work Started",
        "Field worker has started working on civic issue "
                + issue.getIssueCode() + ".",
        "ASSIGNMENT",
        saved.getId()
);
        return saved;
    }

    @Transactional
    public Assignment completeAssignment(UUID assignmentId, UUID actorId, Instant completedAt) {
        Assignment assignment = findById(assignmentId);
        User actor = loadActiveUser(actorId);
        requireAssignedWorkerOrAuthorizedOfficer(actor, assignment);

        Instant timestamp = completedAt != null ? completedAt : Instant.now();
        try {
            assignment.complete(timestamp);
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleViolationException(ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new InvalidOperationException(ex.getMessage());
        }
        // return assignmentRepository.saveAndFlush(assignment);
        Assignment saved = assignmentRepository.saveAndFlush(assignment);

UUID recipientId = actor.getRole() == UserRole.FIELD_WORKER
        ? saved.getAssignedBy().getId()
        : saved.getFieldWorker().getId();

if (!recipientId.equals(actor.getId())) {
    notificationService.createNotification(
            recipientId,
            NotificationType.ASSIGNMENT_STATUS_CHANGED,
            "Assignment Completed",
            "Civic issue "
                    + saved.getCivicIssue().getIssueCode()
                    + " has been marked as completed.",
            "ASSIGNMENT",
            saved.getId()
    );
}

return saved;
    }

    @Transactional
    public Assignment cancelAssignment(UUID assignmentId, UUID officerId, String reason) {
        Assignment assignment = findById(assignmentId);
        User officer = loadActiveUser(officerId);
        requireAuthorizedOfficerOrAdmin(officer, assignment.getCivicIssue());

        try {
            assignment.cancel(reason);
        } catch (IllegalStateException ex) {
            throw new InvalidOperationException(ex.getMessage());
        }
        Assignment saved = assignmentRepository.saveAndFlush(assignment);

        CivicIssue issue = assignment.getCivicIssue();
        historyService.recordEvent(
                issue,
                officer,
                issue.getStatus(),
                issue.getStatus(),
                "Cancelled assignment " + saved.getId()
                        + (reason != null && !reason.isBlank() ? ": " + reason.trim() : ""),
                Instant.now()
        );
        notificationService.createNotification(
        saved.getFieldWorker().getId(),
        NotificationType.ASSIGNMENT_STATUS_CHANGED,
        "Assignment Cancelled",
        "Your assignment for civic issue "
                + issue.getIssueCode()
                + " has been cancelled."
                + (reason != null && !reason.isBlank()
                    ? " Reason: " + reason.trim()
                    : ""),
        "ASSIGNMENT",
        saved.getId()
);
        return saved;
    }

    private User loadActiveUser(UUID userId) {
        if (userId == null) {
            throw new BusinessRuleViolationException("User ID must not be null");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new AccessDeniedException("User account is not active");
        }
        return user;
    }

    private void requireAssignedWorker(User actor, Assignment assignment) {
        if (actor.getRole() != UserRole.FIELD_WORKER
                || !assignment.getFieldWorker().getId().equals(actor.getId())) {
            throw new AccessDeniedException("Only the assigned FIELD_WORKER may perform this action");
        }
    }

    private void requireAssignedWorkerOrAuthorizedOfficer(User actor, Assignment assignment) {
        if (actor.getRole() == UserRole.FIELD_WORKER
                && assignment.getFieldWorker().getId().equals(actor.getId())) {
            return;
        }
        requireAuthorizedOfficerOrAdmin(actor, assignment.getCivicIssue());
    }

    private void requireAuthorizedOfficerOrAdmin(User actor, CivicIssue issue) {
        if (actor.getRole() == UserRole.ADMIN) {
            return;
        }
        if (actor.getRole() != UserRole.DEPARTMENT_OFFICER || issue.getDepartment() == null) {
            throw new AccessDeniedException("Only an authorized DEPARTMENT_OFFICER may manage this assignment");
        }
        boolean belongs = membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(
                actor.getId(), issue.getDepartment().getId()
        );
        if (!belongs) {
            throw new AccessDeniedException("Officer does not belong to the issue's department");
        }
    }
}
