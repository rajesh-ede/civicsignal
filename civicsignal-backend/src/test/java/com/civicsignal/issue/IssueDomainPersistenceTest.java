
package com.civicsignal.issue;

import com.civicsignal.assignment.Assignment;
import com.civicsignal.common.enums.AssignmentStatus;
import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.DuplicateSuggestionStatus;
import com.civicsignal.common.enums.IssuePriority;
import com.civicsignal.common.enums.IssueReportStatus;
import com.civicsignal.common.enums.ResolutionStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.department.Department;
import com.civicsignal.intelligence.DuplicateSuggestion;
import com.civicsignal.report.IssueReport;
import com.civicsignal.resolution.Resolution;
import com.civicsignal.user.User;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class IssueDomainPersistenceTest {

    private static final String DUMMY_HASH =
            "$2a$10$dummyHashForPersistenceTest00000000000000000000000000";

    @Autowired
    private TestEntityManager em;

    private String uniqueSuffix() {
        return UUID.randomUUID().toString()
                .substring(0, 8).toUpperCase();
    }

    private User createUser(String name, UserRole role) {
        String email = "test." + uniqueSuffix().toLowerCase() + "@example.com";

        return em.persistAndFlush(new User(
                name, email, DUMMY_HASH, null, role
        ));
    }

    @Test
    void persistsCompleteCivicIssueLifecycleAcrossPostgreSql() {
        String suffix = uniqueSuffix();

        User citizen = createUser("Priya Citizen", UserRole.CITIZEN);
        User officer = createUser("Arjun Officer", UserRole.DEPARTMENT_OFFICER);
        User worker1 = createUser("Ravi Worker", UserRole.FIELD_WORKER);
        User worker2 = createUser("Deepa Worker", UserRole.FIELD_WORKER);

        Department roads = em.persistAndFlush(new Department(
                "Roads Infrastructure " + suffix,
                "ROAD_" + suffix,
                "Roads department"
        ));

        IssueCategory pothole = em.persistAndFlush(new IssueCategory(
                "Pothole " + suffix,
                "POT_" + suffix,
                "Road surface pothole",
                roads
        ));

        String issueCode = "CS-P7-" + suffix;

        CivicIssue issue = em.persistAndFlush(new CivicIssue(
                issueCode,
                "Large Pothole Near Station",
                "Deep pothole causing damage to two-wheelers during rain",
                pothole,
                roads,
                new BigDecimal("12.971599"),
                new BigDecimal("77.594563"),
                "Station Main Road",
                IssuePriority.HIGH
        ));

        IssueReport report1 = em.persistAndFlush(new IssueReport(
                citizen, pothole, "Big pothole right in the left lane",
                new BigDecimal("12.971600"),
                new BigDecimal("77.594560"),
                "Left lane near gate"
        ));

        IssueReport report2 = em.persistAndFlush(new IssueReport(
                citizen, pothole, "Second citizen sighting of the same pothole",
                new BigDecimal("12.971610"),
                new BigDecimal("77.594570"),
                "Opposite bus stop"
        ));

        report1.linkToIssue(issue);
        em.flush();

        Instant t1 = Instant.now().plusSeconds(1);
        Instant t2 = t1.plusSeconds(3600);
        Instant t3 = t2.plusSeconds(7200);
        Instant t4 = t3.plusSeconds(7200);

        DuplicateSuggestion suggestion = em.persistAndFlush(
                DuplicateSuggestion.create(
                        report2, issue, new BigDecimal("0.9250"), t1
                )
        );

        suggestion.accept(officer, t2);
        em.flush();

        Assignment assignment1 = em.persistAndFlush(
                Assignment.create(issue, worker1, officer, t1, "Initial dispatch")
        );

        assignment1.cancel("Worker reassigned to emergency");
        em.flush();

        Assignment assignment2 = em.persistAndFlush(
                Assignment.create(issue, worker2, officer, t2, "Replacement dispatch")
        );

        assignment2.start(t2.plusSeconds(300));
        em.flush();

        Resolution attempt1 = em.persistAndFlush(
                Resolution.submit(
                        issue, assignment2, worker2, "Temporary gravel fill", t3
                )
        );

        attempt1.reject(
                officer, t3.plusSeconds(600), "Requires permanent asphalt patch"
        );
        em.flush();

        Resolution attempt2 = em.persistAndFlush(
                Resolution.submit(
                        issue, assignment2, worker2,
                        "Permanent hot-mix asphalt patch applied", t4
                )
        );

        attempt2.approve(officer, t4.plusSeconds(600), "Verified on site");
        assignment2.complete(t4.plusSeconds(600));
        em.flush();

        IssueHistory h1 = em.persistAndFlush(IssueHistory.record(
                issue, null, null, CivicIssueStatus.REPORTED,
                "Issue created", t1
        ));

        issue.transitionStatus(CivicIssueStatus.UNDER_REVIEW, t2);

        IssueHistory h2 = em.persistAndFlush(IssueHistory.record(
                issue, officer, CivicIssueStatus.REPORTED,
                CivicIssueStatus.UNDER_REVIEW, "Moved to review", t2
        ));

        issue.transitionStatus(CivicIssueStatus.ASSIGNED, t2);
        issue.transitionStatus(CivicIssueStatus.IN_PROGRESS, t2.plusSeconds(300));
        issue.transitionStatus(CivicIssueStatus.RESOLUTION_SUBMITTED, t4);
        issue.transitionStatus(CivicIssueStatus.RESOLVED, t4.plusSeconds(600));

        em.flush();
        em.clear();

        CivicIssue reloadedIssue = em.find(CivicIssue.class, issue.getId());

        assertEquals(CivicIssueStatus.RESOLVED, reloadedIssue.getStatus());
        assertEquals(IssuePriority.HIGH, reloadedIssue.getPriority());
        assertNotNull(reloadedIssue.getResolvedAt());

        IssueReport reloadedR1 = em.find(IssueReport.class, report1.getId());
        IssueReport reloadedR2 = em.find(IssueReport.class, report2.getId());

        assertEquals(IssueReportStatus.LINKED, reloadedR1.getStatus());
        assertEquals(issue.getId(), reloadedR1.getCivicIssue().getId());
        assertEquals(IssueReportStatus.SUBMITTED, reloadedR2.getStatus());
        assertNull(reloadedR2.getCivicIssue());

        DuplicateSuggestion reloadedSug =
                em.find(DuplicateSuggestion.class, suggestion.getId());

        assertEquals(DuplicateSuggestionStatus.ACCEPTED, reloadedSug.getStatus());
        assertEquals(
                0,
                new BigDecimal("0.9250").compareTo(reloadedSug.getSimilarityScore())
        );

        List<Assignment> assignments = em.getEntityManager()
                .createQuery(
                        "SELECT a FROM Assignment a " +
                        "WHERE a.civicIssue.id = :issueId ORDER BY a.assignedAt",
                        Assignment.class
                )
                .setParameter("issueId", issue.getId())
                .getResultList();

        assertEquals(2, assignments.size());
        assertEquals(AssignmentStatus.CANCELLED, assignments.get(0).getStatus());
        assertEquals(AssignmentStatus.COMPLETED, assignments.get(1).getStatus());

        List<Resolution> resolutions = em.getEntityManager()
                .createQuery(
                        "SELECT r FROM Resolution r " +
                        "WHERE r.assignment.id = :aid ORDER BY r.submittedAt",
                        Resolution.class
                )
                .setParameter("aid", assignment2.getId())
                .getResultList();

        assertEquals(2, resolutions.size());
        assertEquals(ResolutionStatus.REJECTED, resolutions.get(0).getStatus());
        assertEquals(ResolutionStatus.APPROVED, resolutions.get(1).getStatus());

        List<IssueHistory> histories = em.getEntityManager()
                .createQuery(
                        "SELECT h FROM IssueHistory h " +
                        "WHERE h.civicIssue.id = :issueId ORDER BY h.occurredAt",
                        IssueHistory.class
                )
                .setParameter("issueId", issue.getId())
                .getResultList();

        assertEquals(2, histories.size());
        assertEquals(h1.getId(), histories.get(0).getId());
        assertEquals(h2.getId(), histories.get(1).getId());
    }

    @Test
    void enforcesUniqueCategoryCodeAndIssueCodeCaseInsensitively() {
        String suffix = uniqueSuffix();

        em.persistAndFlush(new IssueCategory(
                "Water Leak " + suffix,
                "WATER_" + suffix,
                null,
                null
        ));

        IssueCategory duplicateCategory = new IssueCategory(
                "Water Leak Alt " + suffix,
                ("WATER_" + suffix).toLowerCase(),
                null,
                null
        );

        assertThrows(
                PersistenceException.class,
                () -> em.persistAndFlush(duplicateCategory)
        );
    }

    @Test
    void enforcesUniqueIssueCodeAndDuplicateSuggestionPair() {
        String suffix = uniqueSuffix();

        User citizen = createUser("Duplicate Citizen", UserRole.CITIZEN);

        IssueCategory cat = em.persistAndFlush(new IssueCategory(
                "Sewage " + suffix,
                "SEW_" + suffix,
                null,
                null
        ));

        CivicIssue issue = em.persistAndFlush(new CivicIssue(
                "CS-DUP-" + suffix,
                "Sewage Overflow",
                "Overflowing manhole in residential lane",
                cat,
                null,
                new BigDecimal("12.91"),
                new BigDecimal("77.58"),
                null,
                IssuePriority.CRITICAL
        ));

        IssueReport report = em.persistAndFlush(new IssueReport(
                citizen,
                cat,
                "Sewage water leaking near house",
                new BigDecimal("12.9101"),
                new BigDecimal("77.5801"),
                null
        ));

        Instant now = Instant.parse("2026-06-11T08:00:00Z");

        em.persistAndFlush(DuplicateSuggestion.create(
                report, issue, new BigDecimal("0.8500"), now
        ));

        DuplicateSuggestion duplicateSuggestion = DuplicateSuggestion.create(
                report, issue, new BigDecimal("0.9000"), now
        );

        assertThrows(
                PersistenceException.class,
                () -> em.persistAndFlush(duplicateSuggestion)
        );
    }

    @Test
    void enforcesUniqueCivicIssueCodeAtDatabaseLevel() {
        String suffix = uniqueSuffix();

        IssueCategory cat = em.persistAndFlush(new IssueCategory(
                "Other " + suffix,
                "OTHER_" + suffix,
                null,
                null
        ));

        String issueCode = "CS-UNIQ-" + suffix;

        em.persistAndFlush(new CivicIssue(
                issueCode,
                "First Issue",
                "First issue description text",
                cat,
                null,
                new BigDecimal("12.92"),
                new BigDecimal("77.57"),
                null,
                IssuePriority.LOW
        ));

        CivicIssue dupIssue = new CivicIssue(
                issueCode.toLowerCase(),
                "Second Issue",
                "Second issue description text",
                cat,
                null,
                new BigDecimal("12.93"),
                new BigDecimal("77.56"),
                null,
                IssuePriority.LOW
        );

        assertThrows(
                PersistenceException.class,
                () -> em.persistAndFlush(dupIssue)
        );
    }
}
