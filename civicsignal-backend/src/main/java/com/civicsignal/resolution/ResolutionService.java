package com.civicsignal.resolution;

import com.civicsignal.assignment.Assignment;
import com.civicsignal.assignment.AssignmentRepository;
import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.AssignmentStatus;
import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.ResolutionStatus;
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
import com.civicsignal.report.IssueReport;
import com.civicsignal.report.IssueReportRepository;

import java.util.HashSet;
import java.util.Set;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Application service managing field-worker {@link Resolution} submissions and officer verification.
 *
 * <p>Submitting a resolution moves the issue to {@link CivicIssueStatus#RESOLUTION_SUBMITTED},
 * never directly to {@code RESOLVED}. Only {@link #approveResolution(UUID, UUID, Instant, String)}
 * marks the {@link CivicIssue} as {@code RESOLVED} atomically with the approval and audit log.</p>
 */
@Service
@Transactional(readOnly = true)
public class ResolutionService {

    private final ResolutionRepository resolutionRepository;
    private final AssignmentRepository assignmentRepository;
    private final CivicIssueRepository civicIssueRepository;
    private final UserRepository userRepository;
    private final DepartmentMembershipRepository membershipRepository;
    private final IssueHistoryService historyService;
    private final IssueReportRepository issueReportRepository;
    private final NotificationService notificationService;

  public ResolutionService(
        ResolutionRepository resolutionRepository,
        AssignmentRepository assignmentRepository,
        CivicIssueRepository civicIssueRepository,
        UserRepository userRepository,
        DepartmentMembershipRepository membershipRepository,
        IssueHistoryService historyService,
        IssueReportRepository issueReportRepository,
        NotificationService notificationService
) {
    this.resolutionRepository = resolutionRepository;
    this.assignmentRepository = assignmentRepository;
    this.civicIssueRepository = civicIssueRepository;
    this.userRepository = userRepository;
    this.membershipRepository = membershipRepository;
    this.historyService = historyService;
    this.issueReportRepository = issueReportRepository;
    this.notificationService = notificationService;
}

    @Transactional
    public Resolution submitResolution(
            UUID assignmentId,
            UUID workerId,
            String workDescription,
            Instant submittedAt
    ) {
        if (assignmentId == null) {
            throw new BusinessRuleViolationException("Assignment ID must not be null");
        }
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found with id: " + assignmentId));

        User worker = loadActiveUser(workerId);
        if (worker.getRole() != UserRole.FIELD_WORKER
                || !assignment.getFieldWorker().getId().equals(worker.getId())) {
            throw new AccessDeniedException("Only the assigned FIELD_WORKER may submit a resolution");
        }
        if (assignment.getStatus() == AssignmentStatus.CANCELLED) {
            throw new InvalidOperationException("Cannot submit a resolution for a cancelled assignment");
        }
        if (resolutionRepository.existsByAssignmentIdAndStatus(assignmentId, ResolutionStatus.SUBMITTED)) {
            throw new InvalidOperationException(
                    "A resolution attempt for this assignment is already awaiting review"
            );
        }

        Instant timestamp = submittedAt != null ? submittedAt : Instant.now();
        CivicIssue issue = assignment.getCivicIssue();
        Resolution resolution;
        try {
            resolution = Resolution.submit(issue, assignment, worker, workDescription, timestamp);
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleViolationException(ex.getMessage());
        }

        Resolution saved = resolutionRepository.saveAndFlush(resolution);

        CivicIssueStatus previousStatus = issue.getStatus();
        if (previousStatus.canTransitionTo(CivicIssueStatus.RESOLUTION_SUBMITTED)) {
            issue.transitionStatus(CivicIssueStatus.RESOLUTION_SUBMITTED, timestamp);
            civicIssueRepository.saveAndFlush(issue);
        }

        historyService.recordEvent(
                issue,
                worker,
                previousStatus,
                issue.getStatus(),
                "Resolution attempt " + saved.getId() + " submitted for review",
                timestamp
        );
        return saved;
    }

    public Resolution findById(UUID resolutionId) {
        if (resolutionId == null) {
            throw new BusinessRuleViolationException("Resolution ID must not be null");
        }
        return resolutionRepository.findById(resolutionId)
                .orElseThrow(() -> new ResourceNotFoundException("Resolution not found with id: " + resolutionId));
    }

    public List<Resolution> findByAssignment(UUID assignmentId) {
        if (assignmentId == null) {
            throw new BusinessRuleViolationException("Assignment ID must not be null");
        }
        if (!assignmentRepository.existsById(assignmentId)) {
            throw new ResourceNotFoundException("Assignment not found with id: " + assignmentId);
        }
        return resolutionRepository.findByAssignmentIdOrderBySubmittedAtDesc(assignmentId);
    }

    public List<Resolution> findByIssue(UUID civicIssueId) {
        if (civicIssueId == null) {
            throw new BusinessRuleViolationException("CivicIssue ID must not be null");
        }
        if (!civicIssueRepository.existsById(civicIssueId)) {
            throw new ResourceNotFoundException("CivicIssue not found with id: " + civicIssueId);
        }
        return resolutionRepository.findByCivicIssueIdOrderBySubmittedAtDesc(civicIssueId);
    }

    public Page<Resolution> findAuthorizedByIssue(UUID civicIssueId, UUID actorId, Pageable pageable) {
        if (civicIssueId == null) {
            throw new BusinessRuleViolationException("CivicIssue ID must not be null");
        }
        CivicIssue issue = civicIssueRepository.findById(civicIssueId)
                .orElseThrow(() -> new ResourceNotFoundException("CivicIssue not found with id: " + civicIssueId));
        User actor = loadActiveUser(actorId);
        requireAuthorizedReviewer(actor, issue);
        return resolutionRepository.findByCivicIssueIdOrderBySubmittedAtDesc(civicIssueId, pageable);
    }

    public Resolution findAuthorizedById(UUID resolutionId, UUID actorId) {
        Resolution resolution = findById(resolutionId);
        User actor = loadActiveUser(actorId);
        if (actor.getRole() == UserRole.FIELD_WORKER) {
            if (!resolution.getSubmittedBy().getId().equals(actor.getId())) {
                throw new AccessDeniedException("Field worker may only view their own resolution submissions");
            }
            return resolution;
        }
        requireAuthorizedReviewer(actor, resolution.getCivicIssue());
        return resolution;
    }

    @Transactional
    public Resolution approveResolution(
            UUID resolutionId,
            UUID officerId,
            Instant reviewedAt,
            String remarks
    ) {
        Resolution resolution = findById(resolutionId);
        User officer = loadActiveUser(officerId);
        CivicIssue issue = resolution.getCivicIssue();
        requireAuthorizedReviewer(officer, issue);

        Instant timestamp = reviewedAt != null ? reviewedAt : Instant.now();
        try {
            resolution.approve(officer, timestamp, remarks);
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleViolationException(ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new InvalidOperationException(ex.getMessage());
        }

        Resolution saved = resolutionRepository.saveAndFlush(resolution);

        Assignment assignment = resolution.getAssignment();
        if (assignment.getStatus().canTransitionTo(AssignmentStatus.COMPLETED)) {
            assignment.complete(timestamp);
            assignmentRepository.saveAndFlush(assignment);
        }

        CivicIssueStatus previousStatus = issue.getStatus();
        if (!previousStatus.canTransitionTo(CivicIssueStatus.RESOLVED)) {
            throw new InvalidOperationException(
                    "CivicIssue cannot transition from " + previousStatus + " to RESOLVED"
            );
        }
        issue.transitionStatus(CivicIssueStatus.RESOLVED, timestamp);
        civicIssueRepository.saveAndFlush(issue);

        historyService.recordEvent(
                issue,
                officer,
                previousStatus,
                CivicIssueStatus.RESOLVED,
                "Resolution " + saved.getId() + " approved; issue marked RESOLVED",
                timestamp
        );
        notifyCitizensAboutResolution(
        issue,
        saved,
        true,
        remarks
);
        return saved;
    }
   

    @Transactional
    public Resolution rejectResolution(
            UUID resolutionId,
            UUID officerId,
            Instant reviewedAt,
            String remarks
    ) {
        Resolution resolution = findById(resolutionId);
        User officer = loadActiveUser(officerId);
        CivicIssue issue = resolution.getCivicIssue();
        requireAuthorizedReviewer(officer, issue);

        Instant timestamp = reviewedAt != null ? reviewedAt : Instant.now();
        try {
            resolution.reject(officer, timestamp, remarks);
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleViolationException(ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new InvalidOperationException(ex.getMessage());
        }

        Resolution saved = resolutionRepository.saveAndFlush(resolution);

        CivicIssueStatus previousStatus = issue.getStatus();
        if (previousStatus == CivicIssueStatus.RESOLUTION_SUBMITTED) {
            issue.transitionStatus(CivicIssueStatus.IN_PROGRESS, timestamp);
            civicIssueRepository.saveAndFlush(issue);
        }

        historyService.recordEvent(
                issue,
                officer,
                previousStatus,
                issue.getStatus(),
                "Resolution " + saved.getId() + " rejected"
                        + (remarks != null && !remarks.isBlank() ? ": " + remarks.trim() : ""),
                timestamp
        );
        notifyCitizensAboutResolution(
        issue,
        saved,
        false,
        remarks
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

    private void requireAuthorizedReviewer(User reviewer, CivicIssue issue) {
        if (reviewer.getRole() != UserRole.DEPARTMENT_OFFICER && reviewer.getRole() != UserRole.ADMIN) {
            throw new AccessDeniedException("Only DEPARTMENT_OFFICER or ADMIN may review resolutions");
        }
        if (reviewer.getRole() == UserRole.DEPARTMENT_OFFICER) {
            if (issue.getDepartment() == null) {
                throw new AccessDeniedException("Officer cannot review an issue without an assigned department");
            }
            boolean belongs = membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(
                    reviewer.getId(), issue.getDepartment().getId()
            );
            if (!belongs) {
                throw new AccessDeniedException("Officer does not belong to the issue's department");
            }
        }
    }
    /**
 * Notifies every distinct citizen who submitted a report
 * linked to the specified civic issue.
 *
 * Multiple reports from the same citizen generate only
 * one notification for this resolution review.
 */
private void notifyCitizensAboutResolution(
        CivicIssue issue,
        Resolution resolution,
        boolean approved,
        String remarks
) {
    List<IssueReport> reports =
            issueReportRepository.findByCivicIssueIdOrderByCreatedAtDesc(
                    issue.getId()
            );

    Set<UUID> notifiedCitizenIds = new HashSet<>();

    for (IssueReport report : reports) {

        UUID citizenId = report.getCitizen().getId();

        if (!notifiedCitizenIds.add(citizenId)) {
            continue;
        }

        String title = approved
                ? "Civic Issue Resolved"
                : "Resolution Requires Further Work";

        String message = approved
                ? "Your reported civic issue "
                    + issue.getIssueCode()
                    + " has been resolved successfully."
                : "The submitted resolution for civic issue "
                    + issue.getIssueCode()
                    + " was not approved. Further work is required.";

        if (!approved && remarks != null && !remarks.isBlank()) {
            message += " Review remarks: " + remarks.trim();
        }

        notificationService.createNotification(
                citizenId,
                NotificationType.RESOLUTION_REVIEWED,
                title,
                message,
                "RESOLUTION",
                resolution.getId()
        );
    }
}
}
