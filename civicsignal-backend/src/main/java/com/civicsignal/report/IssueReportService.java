package com.civicsignal.report;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.IssueReportStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.InvalidOperationException;
import com.civicsignal.common.exception.ResourceNotFoundException;
import com.civicsignal.department.DepartmentMembershipRepository;
import com.civicsignal.issue.CivicIssue;
import com.civicsignal.issue.CivicIssueRepository;
import com.civicsignal.issue.IssueCategory;
import com.civicsignal.issue.IssueCategoryRepository;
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
import com.civicsignal.department.DepartmentMembership;
import java.util.Objects;
import com.civicsignal.department.Department;
import java.util.ArrayList;
import com.civicsignal.issue.CivicIssueService;
import com.civicsignal.common.enums.IssuePriority;
import com.civicsignal.department.Department;
import java.util.Locale;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Application service managing individual citizen {@link IssueReport} submissions.
 * Every report is preserved independently even when linked to an existing {@link CivicIssue}.
 */
@Service
@Transactional(readOnly = true)
public class IssueReportService {

    private final IssueReportRepository reportRepository;
    private final IssueCategoryRepository categoryRepository;
    private final CivicIssueRepository civicIssueRepository;
    private final UserRepository userRepository;
    private final DepartmentMembershipRepository membershipRepository;
    private final IssueHistoryService historyService;
    private final NotificationService notificationService;
    private final CivicIssueService civicIssueService;

    public IssueReportService(
        IssueReportRepository reportRepository,
        IssueCategoryRepository categoryRepository,
        CivicIssueRepository civicIssueRepository,
        UserRepository userRepository,
        DepartmentMembershipRepository membershipRepository,
        IssueHistoryService historyService,
        NotificationService notificationService,
        CivicIssueService civicIssueService
) {
        this.reportRepository = reportRepository;
        this.categoryRepository = categoryRepository;
        this.civicIssueRepository = civicIssueRepository;
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.historyService = historyService;
        this.notificationService = notificationService;
        this.civicIssueService = civicIssueService;
    }

    @Transactional
    public IssueReport submitReport(
            UUID citizenId,
            UUID categoryId,
            String description,
            BigDecimal latitude,
            BigDecimal longitude,
            String locationDescription
    ) {
        User citizen = loadActiveUser(citizenId);
        if (citizen.getRole() != UserRole.CITIZEN) {
            throw new AccessDeniedException("Only CITIZEN accounts may submit citizen issue reports");
        }
        if (categoryId == null) {
            throw new BusinessRuleViolationException("Category ID must not be null");
        }
        IssueCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Issue category not found with id: " + categoryId
                ));
        if (!category.isActive()) {
            throw new InvalidOperationException("Cannot submit a report for an inactive issue category");
        }

        IssueReport report;
        try {
            report = new IssueReport(
                    citizen, category, description, latitude, longitude, locationDescription
            );
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new BusinessRuleViolationException(ex.getMessage());
        }
        // return reportRepository.saveAndFlush(report);
        IssueReport saved = reportRepository.saveAndFlush(report);

notifyDepartmentOfficers(saved, category);

return saved;
    }

    public IssueReport findById(UUID reportId) {
        if (reportId == null) {
            throw new BusinessRuleViolationException("Report ID must not be null");
        }
        return reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("IssueReport not found with id: " + reportId));
    }

    public IssueReport findOwnReportById(UUID reportId, UUID citizenId) {
        IssueReport report = findById(reportId);
        User citizen = loadActiveUser(citizenId);
        if (citizen.getRole() != UserRole.CITIZEN || !report.getCitizen().getId().equals(citizen.getId())) {
            throw new AccessDeniedException("Citizens may only view their own reports");
        }
        return report;
    }

    public IssueReport findAuthorizedById(UUID reportId, UUID actorId) {
        IssueReport report = findById(reportId);
        User actor = loadActiveUser(actorId);
        if (actor.getRole() == UserRole.ADMIN) {
            return report;
        }
        if (actor.getRole() == UserRole.CITIZEN) {
            if (!report.getCitizen().getId().equals(actor.getId())) {
                throw new AccessDeniedException("Citizens may only view their own reports");
            }
            return report;
        }
        if (actor.getRole() == UserRole.DEPARTMENT_OFFICER && report.getCivicIssue() != null) {
            requireOfficerOrAdminForIssue(actor, report.getCivicIssue());
            return report;
        }
        throw new AccessDeniedException("You do not have permission to view this report");
    }
    
    @Transactional
public IssueReport findAuthorizedByIdForUpdate(
        UUID reportId,
        UUID actorId
) {
    // First verify the user's existing access permissions.
    findAuthorizedById(reportId, actorId);

    // Then acquire a database lock on the report.
    return reportRepository.findByIdForUpdate(reportId)
            .orElseThrow(() -> new ResourceNotFoundException(
                    "IssueReport not found with id: " + reportId
            ));
}

    public Page<IssueReport> findByCitizen(UUID citizenId, Pageable pageable) {
        if (citizenId == null) {
            throw new BusinessRuleViolationException("Citizen ID must not be null");
        }
        if (!userRepository.existsById(citizenId)) {
            throw new ResourceNotFoundException("User not found with id: " + citizenId);
        }
        return reportRepository.findByCitizenIdOrderByCreatedAtDesc(citizenId, pageable);
    }

    public List<IssueReport> findByCivicIssue(UUID civicIssueId) {
        if (civicIssueId == null) {
            throw new BusinessRuleViolationException("CivicIssue ID must not be null");
        }
        if (!civicIssueRepository.existsById(civicIssueId)) {
            throw new ResourceNotFoundException("CivicIssue not found with id: " + civicIssueId);
        }
        return reportRepository.findByCivicIssueIdOrderByCreatedAtDesc(civicIssueId);
    }
    public Page<IssueReport> findIncomingReports(
        UUID actorId,
        Pageable pageable
) {
    User actor = loadActiveUser(actorId);

    if (actor.getRole() == UserRole.ADMIN) {
        return reportRepository.findIncomingReports(
                categoryRepository.findAll()
                        .stream()
                        .map(IssueCategory::getDefaultDepartment)
                        .filter(Objects::nonNull)
                        .filter(Department::isActive)
                        .map(Department::getId)
                        .distinct()
                        .toList(),
                List.of(
                        IssueReportStatus.SUBMITTED,
                        IssueReportStatus.UNDER_REVIEW
                ),
                pageable
        );
    }

    if (actor.getRole() != UserRole.DEPARTMENT_OFFICER) {
        throw new AccessDeniedException(
                "Only ADMIN or DEPARTMENT_OFFICER may view incoming reports"
        );
    }

    List<UUID> departmentIds = membershipRepository
            .findByUserIdAndActiveTrue(actorId)
            .stream()
            .filter(membership ->
                    membership.getDepartment().isActive()
            )
            .map(membership ->
                    membership.getDepartment().getId()
            )
            .distinct()
            .toList();

    if (departmentIds.isEmpty()) {
        return Page.empty(pageable);
    }

    return reportRepository.findIncomingReports(
            departmentIds,
            List.of(
                    IssueReportStatus.SUBMITTED,
                    IssueReportStatus.UNDER_REVIEW
            ),
            pageable
    );
}

@Transactional
public CivicIssue convertReportToIssue(UUID reportId, UUID actorId) {

    if (reportId == null) {
        throw new BusinessRuleViolationException("Report ID must not be null");
    }

    // Lock the report to prevent simultaneous conversions.
    IssueReport report = reportRepository.findByIdForUpdate(reportId)
            .orElseThrow(() -> new ResourceNotFoundException(
                    "Issue report not found with id: " + reportId
            ));

    User actor = loadActiveUser(actorId);

    if (actor.getRole() != UserRole.ADMIN
            && actor.getRole() != UserRole.DEPARTMENT_OFFICER) {
        throw new AccessDeniedException(
                "Only ADMIN or DEPARTMENT_OFFICER may convert a report"
        );
    }

    if (report.getCivicIssue() != null) {
        throw new InvalidOperationException(
                "This report has already been linked to a civic issue"
        );
    }

    if (report.getStatus() != IssueReportStatus.SUBMITTED
            && report.getStatus() != IssueReportStatus.UNDER_REVIEW) {
        throw new InvalidOperationException(
                "Only submitted or under-review reports can be converted"
        );
    }

    IssueCategory category = report.getCategory();
    Department department = category.getDefaultDepartment();

    if (department == null || !department.isActive()) {
        throw new InvalidOperationException(
                "The report category does not have an active default department"
        );
    }

    // Department officers may convert reports only within their department.
    if (actor.getRole() == UserRole.DEPARTMENT_OFFICER) {
        boolean authorized =
                membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(
                        actor.getId(),
                        department.getId()
                );

        if (!authorized) {
            throw new AccessDeniedException(
                    "You are not authorized to convert reports for this department"
            );
        }
    }

    // Generate a short, practically collision-resistant issue code.
    String issueCode = "CS-" + UUID.randomUUID()
            .toString()
            .replace("-", "")
            .substring(0, 8)
            .toUpperCase(Locale.ROOT);

    String title = category.getName();

    if (title == null || title.trim().length() < 3) {
        title = "Civic issue - " + category.getCode();
    }

    // Create the civic issue using the existing issue service.
    CivicIssue issue = civicIssueService.createIssue(
            issueCode,
            title,
            report.getDescription(),
            category.getId(),
            department.getId(),
            report.getLatitude(),
            report.getLongitude(),
            report.getLocationDescription(),
            IssuePriority.MEDIUM,
            actor.getId()
    );

    // Link the original report to the newly created issue.
    try {
        report.linkToIssue(issue);
    } catch (IllegalStateException ex) {
        throw new InvalidOperationException(ex.getMessage());
    }

    reportRepository.saveAndFlush(report);

    // Notify the citizen about conversion.
    notificationService.createNotification(
            report.getCitizen().getId(),
            NotificationType.GENERAL,
            "Your Report Has Been Accepted",
            "Your report has been converted into civic issue "
                    + issue.getIssueCode() + ".",
            "ISSUE",
            issue.getId()
    );

    return issue;
}


    @Transactional
    public IssueReport updateReportDetails(
            UUID reportId,
            UUID citizenId,
            String description,
            String locationDescription
    ) {
        IssueReport report = findById(reportId);
        User citizen = loadActiveUser(citizenId);
        if (!report.getCitizen().getId().equals(citizen.getId())) {
            throw new AccessDeniedException("Citizens may only update their own reports");
        }
        try {
            report.updateDetails(description, locationDescription);
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleViolationException(ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new InvalidOperationException(ex.getMessage());
        }
        return reportRepository.saveAndFlush(report);
    }

    @Transactional
    public IssueReport linkReportToIssue(UUID reportId, UUID civicIssueId, UUID actorId) {
        if (civicIssueId == null) {
            throw new BusinessRuleViolationException("CivicIssue ID must not be null");
        }
        IssueReport report = findById(reportId);
        CivicIssue issue = civicIssueRepository.findById(civicIssueId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "CivicIssue not found with id: " + civicIssueId
                ));
        User actor = loadActiveUser(actorId);
        requireOfficerOrAdminForIssue(actor, issue);

        try {
            report.linkToIssue(issue);
        } catch (IllegalStateException ex) {
            throw new InvalidOperationException(ex.getMessage());
        }
        IssueReport saved = reportRepository.saveAndFlush(report);

        historyService.recordEvent(
                issue,
                actor,
                issue.getStatus(),
                issue.getStatus(),
                "Linked citizen report " + saved.getId() + " to issue",
                Instant.now()
        );
        return saved;
    }

    @Transactional
    public IssueReport transitionStatus(UUID reportId, IssueReportStatus targetStatus, UUID actorId) {
        if (targetStatus == null) {
            throw new BusinessRuleViolationException("Target status must not be null");
        }
        IssueReport report = findById(reportId);
        User actor = loadActiveUser(actorId);
        if (actor.getRole() != UserRole.ADMIN && actor.getRole() != UserRole.DEPARTMENT_OFFICER) {
            throw new AccessDeniedException("Only ADMIN or DEPARTMENT_OFFICER may change report status");
        }
        if (actor.getRole() == UserRole.DEPARTMENT_OFFICER && report.getCivicIssue() != null) {
            requireOfficerOrAdminForIssue(actor, report.getCivicIssue());
        }

        try {
            report.transitionStatus(targetStatus);
        } catch (IllegalStateException ex) {
            throw new InvalidOperationException(ex.getMessage());
        }
        // return reportRepository.saveAndFlush(report);
        IssueReport saved = reportRepository.saveAndFlush(report);

notificationService.createNotification(
        saved.getCitizen().getId(),
        NotificationType.REPORT_STATUS_CHANGED,
        "Your Report Status Has Changed",
        "Your civic issue report status has been updated to "
                + targetStatus.name() + ".",
        "REPORT",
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
    }private void notifyDepartmentOfficers(IssueReport report, IssueCategory category) {

    if (category.getDefaultDepartment() == null) {
        return;
    }

    if (!category.getDefaultDepartment().isActive()) {
        return;
    }

    List<DepartmentMembership> memberships =
            membershipRepository.findByDepartmentIdAndActiveTrue(
                    category.getDefaultDepartment().getId()
            );

    for (DepartmentMembership membership : memberships) {

        User officer = membership.getUser();

        if (officer.getRole() != UserRole.DEPARTMENT_OFFICER) {
            continue;
        }

        if (officer.getStatus() != AccountStatus.ACTIVE) {
            continue;
        }

        notificationService.createNotification(
                officer.getId(),
                NotificationType.GENERAL,
                "New Civic Issue Report",
                "A new citizen report has been submitted under category "
                        + category.getName()
                        + ". Report ID: " + report.getId(),
                "REPORT",
                report.getId()
        );
    }
}

    private void requireOfficerOrAdminForIssue(User actor, CivicIssue issue) {
        if (actor.getRole() == UserRole.ADMIN) {
            return;
        }
        if (actor.getRole() != UserRole.DEPARTMENT_OFFICER) {
            throw new AccessDeniedException("Only ADMIN or an authorized DEPARTMENT_OFFICER may perform this action");
        }
        if (issue.getDepartment() == null) {
            throw new AccessDeniedException("Officer cannot act on an issue without an assigned department");
        }
        boolean authorized = membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(
                actor.getId(), issue.getDepartment().getId()
        );
        if (!authorized) {
            throw new AccessDeniedException("Officer does not belong to the issue's assigned department");
        }
    }
}
