
package com.civicsignal.issue;

import com.civicsignal.assignment.Assignment;
import com.civicsignal.assignment.AssignmentRepository;
import com.civicsignal.assignment.AssignmentService;
import com.civicsignal.common.enums.AssignmentStatus;
import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.DuplicateSuggestionStatus;
import com.civicsignal.common.enums.IssuePriority;
import com.civicsignal.common.enums.ResolutionStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.InvalidOperationException;
import com.civicsignal.common.exception.ResourceAlreadyExistsException;
import com.civicsignal.department.Department;
import com.civicsignal.department.DepartmentMembershipRepository;
import com.civicsignal.department.DepartmentRepository;
import com.civicsignal.intelligence.DuplicateSuggestion;
import com.civicsignal.intelligence.DuplicateSuggestionRepository;
import com.civicsignal.intelligence.DuplicateSuggestionService;
import com.civicsignal.notification.NotificationService;
import com.civicsignal.report.IssueReport;
import com.civicsignal.report.IssueReportRepository;
import com.civicsignal.report.IssueReportService;
import com.civicsignal.resolution.ResolutionRepository;
import com.civicsignal.resolution.ResolutionService;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class Phase8ServicesUnitTest {

    private static final String DUMMY_HASH =
            "$2a$10$dummyHashForServiceUnitTest00000000000000000000000000";

    @Mock
    private IssueCategoryRepository categoryRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private CivicIssueRepository issueRepository;

    @Mock
    private IssueReportRepository reportRepository;

    @Mock
    private AssignmentRepository assignmentRepository;

    @Mock
    private ResolutionRepository resolutionRepository;

    @Mock
    private DuplicateSuggestionRepository suggestionRepository;

    @Mock
    private DepartmentMembershipRepository membershipRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private IssueHistoryService historyService;

    @Mock
    private NotificationService notificationService;

    // Required by the updated IssueReportService constructor.
    @Mock
    private CivicIssueService civicIssueService;

    @Test
    void categoryServiceRejectsDuplicatesAndInactiveUpdates() {

        IssueCategoryService service =
                new IssueCategoryService(categoryRepository, departmentRepository);

        when(categoryRepository.existsByNameIgnoreCase("Pothole"))
                .thenReturn(false);

        when(categoryRepository.existsByCodeIgnoreCase("POTHOLE"))
                .thenReturn(true);

        assertThrows(
                ResourceAlreadyExistsException.class,
                () -> service.createCategory("Pothole", "pothole", null, null)
        );

        UUID catId = UUID.randomUUID();

        IssueCategory inactive =
                persistedCategory(catId, "Old", "OLD", false, null);

        when(categoryRepository.findById(catId))
                .thenReturn(Optional.of(inactive));

        assertThrows(
                InvalidOperationException.class,
                () -> service.updateCategory(
                        catId, "New Name", null, null, null
                )
        );
    }

    @Test
    void issueServiceBlocksDirectResolvedTransitionAndRecordsHistory() {

        CivicIssueService service = new CivicIssueService(
                issueRepository,
                categoryRepository,
                departmentRepository,
                membershipRepository,
                userRepository,
                historyService
        );

        UUID deptId = UUID.randomUUID();
        UUID issueId = UUID.randomUUID();
        UUID officerId = UUID.randomUUID();

        Department dept =
                persistedDepartment(deptId, "Roads", "ROADS", true);

        IssueCategory cat =
                persistedCategory(
                        UUID.randomUUID(), "Pothole", "POTHOLE", true, dept
                );

        CivicIssue issue =
                persistedIssue(
                        issueId,
                        "CS-100",
                        cat,
                        dept,
                        CivicIssueStatus.RESOLUTION_SUBMITTED
                );

        User officer =
                persistedUser(
                        officerId, "off@example.com", UserRole.DEPARTMENT_OFFICER
                );

        assertThrows(
                InvalidOperationException.class,
                () -> service.transitionStatus(
                        issueId,
                        CivicIssueStatus.RESOLVED,
                        officerId,
                        "bypass"
                )
        );

        when(issueRepository.findById(issueId))
                .thenReturn(Optional.of(issue));

        when(userRepository.findById(officerId))
                .thenReturn(Optional.of(officer));

        when(membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(
                officerId, deptId
        )).thenReturn(true);

        when(issueRepository.saveAndFlush(issue))
                .thenReturn(issue);

        CivicIssue updated = service.transitionStatus(
                issueId,
                CivicIssueStatus.IN_PROGRESS,
                officerId,
                "Needs rework"
        );

        assertEquals(CivicIssueStatus.IN_PROGRESS, updated.getStatus());

        verify(historyService).recordEvent(
                eq(issue),
                eq(officer),
                eq(CivicIssueStatus.RESOLUTION_SUBMITTED),
                eq(CivicIssueStatus.IN_PROGRESS),
                eq("Needs rework"),
                any(Instant.class)
        );
    }

    @Test
    void reportServiceRestrictsSubmissionToCitizensAndEnforcesOwnership() {

        IssueReportService service = new IssueReportService(
                reportRepository,
                categoryRepository,
                issueRepository,
                userRepository,
                membershipRepository,
                historyService,
                notificationService,
                civicIssueService
        );

        UUID citizen1Id = UUID.randomUUID();
        UUID citizen2Id = UUID.randomUUID();
        UUID officerId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        UUID reportId = UUID.randomUUID();

        User citizen1 =
                persistedUser(citizen1Id, "c1@example.com", UserRole.CITIZEN);

        User citizen2 =
                persistedUser(citizen2Id, "c2@example.com", UserRole.CITIZEN);

        User officer =
                persistedUser(
                        officerId, "o@example.com", UserRole.DEPARTMENT_OFFICER
                );

        IssueCategory inactiveCat =
                persistedCategory(catId, "Old", "OLD_CAT", false, null);

        when(userRepository.findById(officerId))
                .thenReturn(Optional.of(officer));

        assertThrows(
                AccessDeniedException.class,
                () -> service.submitReport(
                        officerId,
                        catId,
                        "Officer cannot submit",
                        new BigDecimal("12.9"),
                        new BigDecimal("77.5"),
                        null
                )
        );

        when(userRepository.findById(citizen1Id))
                .thenReturn(Optional.of(citizen1));

        when(categoryRepository.findById(catId))
                .thenReturn(Optional.of(inactiveCat));

        assertThrows(
                InvalidOperationException.class,
                () -> service.submitReport(
                        citizen1Id,
                        catId,
                        "Inactive category",
                        new BigDecimal("12.9"),
                        new BigDecimal("77.5"),
                        null
                )
        );

        IssueCategory activeCat =
                persistedCategory(catId, "Pothole", "POTHOLE", true, null);

        IssueReport report = new IssueReport(
                citizen1,
                activeCat,
                "Original description",
                new BigDecimal("12.9"),
                new BigDecimal("77.5"),
                "Main Rd"
        );

        ReflectionTestUtils.setField(report, "id", reportId);

        when(reportRepository.findById(reportId))
                .thenReturn(Optional.of(report));

        when(userRepository.findById(citizen2Id))
                .thenReturn(Optional.of(citizen2));

        assertThrows(
                AccessDeniedException.class,
                () -> service.updateReportDetails(
                        reportId,
                        citizen2Id,
                        "Tampered text",
                        "Elsewhere"
                )
        );
    }

    @Test
    void assignmentServiceRequiresDepartmentOfficerAndActiveDepartmentMemberships() {

        AssignmentService service = new AssignmentService(
                assignmentRepository,
                issueRepository,
                userRepository,
                membershipRepository,
                historyService,
                notificationService
        );

        UUID deptId = UUID.randomUUID();
        UUID issueId = UUID.randomUUID();
        UUID officerId = UUID.randomUUID();
        UUID workerId = UUID.randomUUID();
        UUID citizenId = UUID.randomUUID();

        Department dept =
                persistedDepartment(deptId, "Water", "WATER", true);

        IssueCategory cat =
                persistedCategory(
                        UUID.randomUUID(), "Leak", "WATER_LEAK", true, dept
                );

        CivicIssue issue =
                persistedIssue(
                        issueId,
                        "CS-200",
                        cat,
                        dept,
                        CivicIssueStatus.UNDER_REVIEW
                );

        User officer =
                persistedUser(
                        officerId, "off@example.com", UserRole.DEPARTMENT_OFFICER
                );

        User worker =
                persistedUser(workerId, "wrk@example.com", UserRole.FIELD_WORKER);

        User citizen =
                persistedUser(citizenId, "cit@example.com", UserRole.CITIZEN);

        when(issueRepository.findById(issueId))
                .thenReturn(Optional.of(issue));

        when(userRepository.findById(citizenId))
                .thenReturn(Optional.of(citizen));

        when(userRepository.findById(officerId))
                .thenReturn(Optional.of(officer));

        when(userRepository.findById(workerId))
                .thenReturn(Optional.of(worker));

        // Citizen cannot assign.
        assertThrows(
                AccessDeniedException.class,
                () -> service.assignIssue(
                        issueId, workerId, citizenId, Instant.now(), null
                )
        );

        // Officer outside department cannot assign.
        when(membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(
                officerId, deptId
        )).thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> service.assignIssue(
                        issueId, workerId, officerId, Instant.now(), null
                )
        );

        // Worker outside department cannot be assigned.
        when(membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(
                officerId, deptId
        )).thenReturn(true);

        when(membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(
                workerId, deptId
        )).thenReturn(false);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> service.assignIssue(
                        issueId, workerId, officerId, Instant.now(), null
                )
        );

        // Valid assignment succeeds and transitions issue to ASSIGNED.
        when(membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(
                workerId, deptId
        )).thenReturn(true);

        when(assignmentRepository.saveAndFlush(any(Assignment.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        when(issueRepository.saveAndFlush(issue))
                .thenReturn(issue);

        Assignment created = service.assignIssue(
                issueId,
                workerId,
                officerId,
                Instant.now(),
                "Check pipe valve"
        );

        assertEquals(AssignmentStatus.ASSIGNED, created.getStatus());
        assertEquals(CivicIssueStatus.ASSIGNED, issue.getStatus());
    }

    @Test
    void resolutionServicePreventsPendingDuplicateAndUnauthorizedReview() {

        ResolutionService service = new ResolutionService(
                resolutionRepository,
                assignmentRepository,
                issueRepository,
                userRepository,
                membershipRepository,
                historyService,
                reportRepository,
                notificationService
        );

        UUID deptId = UUID.randomUUID();
        UUID issueId = UUID.randomUUID();
        UUID officerId = UUID.randomUUID();
        UUID workerId = UUID.randomUUID();
        UUID otherWorkerId = UUID.randomUUID();
        UUID assignmentId = UUID.randomUUID();

        Department dept =
                persistedDepartment(deptId, "Roads", "ROADS", true);

        IssueCategory cat =
                persistedCategory(
                        UUID.randomUUID(), "Pothole", "POTHOLE", true, dept
                );

        CivicIssue issue =
                persistedIssue(
                        issueId,
                        "CS-300",
                        cat,
                        dept,
                        CivicIssueStatus.IN_PROGRESS
                );

        User officer =
                persistedUser(
                        officerId, "off@example.com", UserRole.DEPARTMENT_OFFICER
                );

        User worker =
                persistedUser(workerId, "w1@example.com", UserRole.FIELD_WORKER);

        User otherWorker =
                persistedUser(
                        otherWorkerId, "w2@example.com", UserRole.FIELD_WORKER
                );

        Instant assignedAt = Instant.now().minusSeconds(600);

        Assignment assignment =
                Assignment.create(issue, worker, officer, assignedAt, null);

        assignment.start(assignedAt.plusSeconds(60));

        ReflectionTestUtils.setField(assignment, "id", assignmentId);

        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(assignment));

        when(userRepository.findById(otherWorkerId))
                .thenReturn(Optional.of(otherWorker));

        assertThrows(
                AccessDeniedException.class,
                () -> service.submitResolution(
                        assignmentId,
                        otherWorkerId,
                        "Wrong worker",
                        Instant.now()
                )
        );

        when(userRepository.findById(workerId))
                .thenReturn(Optional.of(worker));

        when(resolutionRepository.existsByAssignmentIdAndStatus(
                assignmentId, ResolutionStatus.SUBMITTED
        )).thenReturn(true);

        assertThrows(
                InvalidOperationException.class,
                () -> service.submitResolution(
                        assignmentId,
                        workerId,
                        "Duplicate pending",
                        Instant.now()
                )
        );
    }

    @Test
    void duplicateSuggestionServiceRejectsDuplicatePairsAndLinksOnAccept() {

        IssueReportService reportService = new IssueReportService(
                reportRepository,
                categoryRepository,
                issueRepository,
                userRepository,
                membershipRepository,
                historyService,
                notificationService,
                civicIssueService
        );

        DuplicateSuggestionService service = new DuplicateSuggestionService(
                suggestionRepository,
                reportRepository,
                issueRepository,
                userRepository,
                membershipRepository,
                reportService
        );

        UUID deptId = UUID.randomUUID();
        UUID reportId = UUID.randomUUID();
        UUID issueId = UUID.randomUUID();
        UUID officerId = UUID.randomUUID();
        UUID suggestionId = UUID.randomUUID();

        Department dept =
                persistedDepartment(deptId, "Sanitation", "SANITATION", true);

        IssueCategory cat =
                persistedCategory(
                        UUID.randomUUID(), "Waste", "WASTE", true, dept
                );

        User citizen =
                persistedUser(
                        UUID.randomUUID(), "cit@example.com", UserRole.CITIZEN
                );

        User officer =
                persistedUser(
                        officerId, "off@example.com", UserRole.DEPARTMENT_OFFICER
                );

        CivicIssue issue =
                persistedIssue(
                        issueId,
                        "CS-400",
                        cat,
                        dept,
                        CivicIssueStatus.UNDER_REVIEW
                );

        IssueReport report = new IssueReport(
                citizen,
                cat,
                "Overflowing garbage bin",
                new BigDecimal("12.9"),
                new BigDecimal("77.5"),
                null
        );

        ReflectionTestUtils.setField(report, "id", reportId);

        when(reportRepository.findById(reportId))
                .thenReturn(Optional.of(report));

        when(issueRepository.findById(issueId))
                .thenReturn(Optional.of(issue));

        when(suggestionRepository.existsBySourceReportIdAndSuggestedIssueId(
                reportId, issueId
        )).thenReturn(true);

        assertThrows(
                ResourceAlreadyExistsException.class,
                () -> service.createSuggestion(
                        reportId,
                        issueId,
                        new BigDecimal("0.9"),
                        Instant.now()
                )
        );

        Instant createdAt = Instant.now().minusSeconds(60);

        DuplicateSuggestion suggestion =
                DuplicateSuggestion.create(
                        report, issue, new BigDecimal("0.91"), createdAt
                );

        ReflectionTestUtils.setField(suggestion, "id", suggestionId);

        when(suggestionRepository.findById(suggestionId))
                .thenReturn(Optional.of(suggestion));

        when(userRepository.findById(officerId))
                .thenReturn(Optional.of(officer));

        when(membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(
                officerId, deptId
        )).thenReturn(true);

        when(suggestionRepository.saveAndFlush(suggestion))
                .thenReturn(suggestion);

        when(reportRepository.saveAndFlush(report))
                .thenReturn(report);

        DuplicateSuggestion accepted =
                service.acceptSuggestion(suggestionId, officerId, Instant.now());

        assertEquals(DuplicateSuggestionStatus.ACCEPTED, accepted.getStatus());
        assertEquals(issue, report.getCivicIssue());
    }

    private static User persistedUser(UUID id, String email, UserRole role) {

        User user = new User(
                "Test User",
                email,
                DUMMY_HASH,
                null,
                role
        );

        ReflectionTestUtils.setField(user, "id", id);

        return user;
    }

    private static Department persistedDepartment(
            UUID id,
            String name,
            String code,
            boolean active
    ) {

        Department department = new Department(name, code, null);

        ReflectionTestUtils.setField(department, "id", id);

        if (!active) {
            department.deactivate();
        }

        return department;
    }

    private static IssueCategory persistedCategory(
            UUID id,
            String name,
            String code,
            boolean active,
            Department defaultDept
    ) {

        IssueCategory category =
                new IssueCategory(name, code, null, defaultDept);

        ReflectionTestUtils.setField(category, "id", id);

        if (!active) {
            category.deactivate();
        }

        return category;
    }

    private static CivicIssue persistedIssue(
            UUID id,
            String code,
            IssueCategory category,
            Department department,
            CivicIssueStatus status
    ) {

        CivicIssue issue = new CivicIssue(
                code,
                "Issue Title",
                "Detailed issue description",
                category,
                department,
                new BigDecimal("12.97"),
                new BigDecimal("77.59"),
                null,
                IssuePriority.MEDIUM
        );

        ReflectionTestUtils.setField(issue, "id", id);
        ReflectionTestUtils.setField(issue, "status", status);

        return issue;
    }
}
