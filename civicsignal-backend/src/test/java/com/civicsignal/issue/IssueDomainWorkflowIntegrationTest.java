package com.civicsignal.issue;

import com.civicsignal.assignment.Assignment;
import com.civicsignal.assignment.AssignmentRepository;
import com.civicsignal.assignment.AssignmentService;
import com.civicsignal.common.enums.AssignmentStatus;
import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.DuplicateSuggestionStatus;
import com.civicsignal.common.enums.IssuePriority;
import com.civicsignal.common.enums.IssueReportStatus;
import com.civicsignal.common.enums.ResolutionStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.common.exception.InvalidOperationException;
import com.civicsignal.department.Department;
import com.civicsignal.department.DepartmentMembershipRepository;
import com.civicsignal.department.DepartmentMembershipService;
import com.civicsignal.department.DepartmentRepository;
import com.civicsignal.department.DepartmentService;
import com.civicsignal.intelligence.DuplicateSuggestion;
import com.civicsignal.intelligence.DuplicateSuggestionRepository;
import com.civicsignal.intelligence.DuplicateSuggestionService;
import com.civicsignal.report.IssueReport;
import com.civicsignal.report.IssueReportRepository;
import com.civicsignal.report.IssueReportService;
import com.civicsignal.resolution.Resolution;
import com.civicsignal.resolution.ResolutionRepository;
import com.civicsignal.resolution.ResolutionService;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import com.civicsignal.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.support.TransactionTemplate;
import com.civicsignal.notification.NotificationRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class IssueDomainWorkflowIntegrationTest {

    private static final String DUMMY_HASH = "$2a$10$dummyHashForWorkflowIntegration0000000000000000000000";

    @Autowired private UserService userService;
    @Autowired private DepartmentService departmentService;
    @Autowired private DepartmentMembershipService membershipService;
    @Autowired private IssueCategoryService categoryService;
    @Autowired private CivicIssueService issueService;
    @Autowired private IssueReportService reportService;
    @Autowired private AssignmentService assignmentService;
    @Autowired private ResolutionService resolutionService;
    @Autowired private IssueHistoryService historyService;
    @Autowired private DuplicateSuggestionService suggestionService;

    @Autowired private UserRepository userRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private DepartmentMembershipRepository membershipRepository;
    @Autowired private IssueCategoryRepository categoryRepository;
    @Autowired private CivicIssueRepository issueRepository;
    @Autowired private IssueReportRepository reportRepository;
    @Autowired private AssignmentRepository assignmentRepository;
    @Autowired private ResolutionRepository resolutionRepository;
    @Autowired private IssueHistoryRepository historyRepository;
    @Autowired private DuplicateSuggestionRepository suggestionRepository;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private EntityManager entityManager;

    @Test
    void executesFullEndToEndIssueResolutionWorkflowAndPreservesAuditHistory() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User citizen = null;
        User officer = null;
        User worker = null;
        Department roads = null;
        IssueCategory category = null;
        CivicIssue issue = null;

        try {
            Instant base = Instant.now().plusSeconds(1);

            citizen = userService.registerUser(
                    "Citizen WF", "citwf." + suffix + "@example.com", DUMMY_HASH, null, UserRole.CITIZEN);
            officer = userService.registerUser(
                    "Officer WF", "offwf." + suffix + "@example.com", DUMMY_HASH, null, UserRole.DEPARTMENT_OFFICER);
            worker = userService.registerUser(
                    "Worker WF", "wrkwf." + suffix + "@example.com", DUMMY_HASH, null, UserRole.FIELD_WORKER);
            roads = departmentService.createDepartment("WF Roads " + suffix, "WFR_" + suffix, null);

            membershipService.assignMembership(officer.getId(), roads.getId(), true, base);
            membershipService.assignMembership(worker.getId(), roads.getId(), true, base);

            category = categoryService.createCategory(
                    "WF Pothole " + suffix, "WFP_" + suffix, "Pothole category", roads.getId());

            issue = issueService.createIssue(
                    "CS-WF-" + suffix, "Main Road Pothole", "Deep pothole near bus stand",
                    category.getId(), roads.getId(),
                    new BigDecimal("12.971600"), new BigDecimal("77.594563"), "Bus stand",
                    IssuePriority.HIGH, officer.getId()
            );

            IssueReport report = reportService.submitReport(
                    citizen.getId(), category.getId(), "Same pothole spotted by citizen",
                    new BigDecimal("12.971610"), new BigDecimal("77.594570"), "Near shelter"
            );

            // Suggest duplicate & accept -> atomically links report to issue.
            DuplicateSuggestion suggestion = suggestionService.createSuggestion(
                    report.getId(), issue.getId(), new BigDecimal("0.9400"), base);
            DuplicateSuggestion accepted = suggestionService.acceptSuggestion(
                    suggestion.getId(), officer.getId(), base.plusSeconds(10));
            assertEquals(DuplicateSuggestionStatus.ACCEPTED, accepted.getStatus());
            assertEquals(IssueReportStatus.LINKED, reportService.findById(report.getId()).getStatus());
            assertEquals(issue.getId(), reportService.findById(report.getId()).getCivicIssue().getId());

            // Officer assigns issue -> worker accepts & starts.
            Assignment assignment = assignmentService.assignIssue(
                    issue.getId(), worker.getId(), officer.getId(), base.plusSeconds(20), "Patch pothole");
            assignmentService.acceptAssignment(assignment.getId(), worker.getId());
            assignmentService.startAssignment(assignment.getId(), worker.getId(), base.plusSeconds(30));
            assertEquals(CivicIssueStatus.IN_PROGRESS, issueService.findById(issue.getId()).getStatus());

            // First resolution attempt submitted & rejected -> issue returns to IN_PROGRESS.
            Resolution attempt1 = resolutionService.submitResolution(
                    assignment.getId(), worker.getId(), "Temporary loose gravel fill", base.plusSeconds(40));
            assertEquals(CivicIssueStatus.RESOLUTION_SUBMITTED, issueService.findById(issue.getId()).getStatus());

            Resolution rejected = resolutionService.rejectResolution(
                    attempt1.getId(), officer.getId(), base.plusSeconds(50), "Needs hot-mix asphalt");
            assertEquals(ResolutionStatus.REJECTED, rejected.getStatus());
            assertEquals(CivicIssueStatus.IN_PROGRESS, issueService.findById(issue.getId()).getStatus());

            // Second attempt submitted & approved -> assignment COMPLETED & issue RESOLVED atomically.
            Resolution attempt2 = resolutionService.submitResolution(
                    assignment.getId(), worker.getId(), "Permanent hot-mix asphalt applied", base.plusSeconds(60));
            Resolution approved = resolutionService.approveResolution(
                    attempt2.getId(), officer.getId(), base.plusSeconds(70), "Inspected and verified");
            assertEquals(ResolutionStatus.APPROVED, approved.getStatus());

            CivicIssue finalIssue = issueService.findById(issue.getId());
            assertEquals(CivicIssueStatus.RESOLVED, finalIssue.getStatus());
            assertNotNull(finalIssue.getResolvedAt());
            assertEquals(AssignmentStatus.COMPLETED, assignmentService.findById(assignment.getId()).getStatus());
            assertEquals(2, resolutionService.findByAssignment(assignment.getId()).size());
            assertEquals(1, suggestionService.findByReport(report.getId()).size());
            assertEquals(0, suggestionService.findPendingSuggestions(PageRequest.of(0, 10)).getTotalElements());

            List<IssueHistory> history = historyService.findHistoryChronological(issue.getId());
            assertEquals(CivicIssueStatus.REPORTED, history.get(0).getNewStatus());
            assertEquals(CivicIssueStatus.RESOLVED, history.get(history.size() - 1).getNewStatus());
        } finally {
            cleanup(issue, category, roads, citizen, officer, worker);
        }
    }

    @Test
    void rollsBackIssueStatusAndResolutionWhenMultiEntityTransactionFails() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User officer = null;
        User worker = null;
        Department roads = null;
        IssueCategory category = null;
        CivicIssue issue = null;

        try {
            Instant base = Instant.now().plusSeconds(1);

            officer = userService.registerUser(
                    "Officer RB", "offrb." + suffix + "@example.com", DUMMY_HASH, null, UserRole.DEPARTMENT_OFFICER);
            worker = userService.registerUser(
                    "Worker RB", "wrkrb." + suffix + "@example.com", DUMMY_HASH, null, UserRole.FIELD_WORKER);
            roads = departmentService.createDepartment("RB Roads " + suffix, "RBR8_" + suffix, null);

            membershipService.assignMembership(officer.getId(), roads.getId(), true, base);
            membershipService.assignMembership(worker.getId(), roads.getId(), true, base);

            category = categoryService.createCategory(
                    "RB Cat " + suffix, "RBC8_" + suffix, null, roads.getId());
            issue = issueService.createIssue(
                    "CS-RB-" + suffix, "Rollback Issue", "Testing rollback behavior",
                    category.getId(), roads.getId(),
                    new BigDecimal("12.95"), new BigDecimal("77.55"), null,
                    IssuePriority.MEDIUM, officer.getId()
            );

            UUID issueId = issue.getId();
            UUID officerId = officer.getId();
            int initialHistoryCount = historyService.findHistoryChronological(issueId).size();

            assertThrows(InvalidOperationException.class, () ->
                    transactionTemplate.executeWithoutResult(status -> {
                        issueService.transitionStatus(issueId, CivicIssueStatus.UNDER_REVIEW, officerId, "Start triage");
                        // Forbidden direct jump to RESOLVED triggers rollback of the entire transaction.
                        issueService.transitionStatus(issueId, CivicIssueStatus.RESOLVED, officerId, "Illegal bypass");
                    })
            );

            assertEquals(CivicIssueStatus.REPORTED, issueService.findById(issueId).getStatus());
            assertEquals(initialHistoryCount, historyService.findHistoryChronological(issueId).size());
        } finally {
            cleanup(issue, category, roads, officer, worker);
        }
    }

    
private void cleanup(
        CivicIssue issue,
        IssueCategory category,
        Department dept,
        User... users) {

    transactionTemplate.executeWithoutResult(status -> {

        if (issue != null) {
            suggestionRepository.deleteAllInBatch(
                suggestionRepository.findBySuggestedIssueIdOrderByCreatedAtDesc(
                    issue.getId()
                )
            );

            resolutionRepository.deleteAllInBatch(
                resolutionRepository.findByCivicIssueIdOrderBySubmittedAtDesc(
                    issue.getId()
                )
            );

            assignmentRepository.deleteAllInBatch(
                assignmentRepository.findByCivicIssueIdOrderByAssignedAtDesc(
                    issue.getId()
                )
            );

            reportRepository.deleteAllInBatch(
                reportRepository.findByCivicIssueIdOrderByCreatedAtDesc(
                    issue.getId()
                )
            );

            historyRepository.deleteAllInBatch(
                historyRepository.findByCivicIssueIdOrderByOccurredAtAsc(
                    issue.getId()
                )
            );

            issueRepository.deleteById(issue.getId());
        }

        for (User user : users) {
            if (user != null) {
                notificationRepository.deleteAllByUserId(user.getId());

                reportRepository.deleteAllInBatch(
                    reportRepository.findByCitizenIdOrderByCreatedAtDesc(
                        user.getId()
                    )
                );

                membershipRepository.deleteAllInBatch(
                    membershipRepository.findByUserIdOrderByJoinedAtDesc(
                        user.getId()
                    )
                );
            }
        }

        if (category != null) {
            categoryRepository.deleteById(category.getId());
        }

        if (dept != null) {
            departmentRepository.deleteById(dept.getId());
        }
        entityManager.flush();
        entityManager.clear();


        for (User user : users) {
            if (user != null) {
                userRepository.deleteById(user.getId());
            }
        }
    });
}
}