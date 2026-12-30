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
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IssueDomainUnitTest {

    private static final String DUMMY_HASH = "$2a$10$dummyHashForDomainUnitTest000000000000000000000000000";

    @Test
    void validatesCategoryNormalizationAndCodeFormat() {
        Department roads = new Department("Roads and Infrastructure", "ROADS", null);
        IssueCategory category = new IssueCategory("  Pothole  ", "  pothole ", "  Road pothole ", roads);

        assertEquals("Pothole", category.getName());
        assertEquals("POTHOLE", category.getCode());
        assertEquals("Road pothole", category.getDescription());
        assertTrue(category.isActive());

        assertThrows(IllegalArgumentException.class,
                () -> new IssueCategory("Bad", "123_INVALID", null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new IssueCategory("A", "OK_CODE", null, null));
    }

    @Test
    void validatesCivicIssueCoordinatesAndLifecycleTransitions() {
        IssueCategory category = new IssueCategory("Pothole", "POTHOLE", null, null);
        BigDecimal lat = new BigDecimal("12.971599");
        BigDecimal lon = new BigDecimal("77.594563");

        assertThrows(IllegalArgumentException.class, () ->
                new CivicIssue("cs-001", "Deep Pothole", "Large pothole on main road",
                        category, null, new BigDecimal("91.0"), lon, null, IssuePriority.HIGH));
        assertThrows(IllegalArgumentException.class, () ->
                new CivicIssue("cs-001", "Deep Pothole", "Large pothole on main road",
                        category, null, lat, new BigDecimal("-181.0"), null, IssuePriority.HIGH));

        CivicIssue issue = new CivicIssue(
                "cs-2026-0001",
                "Deep Pothole on MG Road",
                "Large pothole causing traffic slowdown near metro station",
                category,
                null,
                lat,
                lon,
                "MG Road, Bengaluru",
                IssuePriority.HIGH
        );
        assertEquals("CS-2026-0001", issue.getIssueCode());
        assertEquals(CivicIssueStatus.REPORTED, issue.getStatus());
        assertNull(issue.getResolvedAt());

        // Cannot jump straight from REPORTED to RESOLVED.
        Instant now = Instant.parse("2026-06-01T10:00:00Z");
        assertThrows(IllegalStateException.class,
                () -> issue.transitionStatus(CivicIssueStatus.RESOLVED, now));

        issue.transitionStatus(CivicIssueStatus.UNDER_REVIEW, now);
        issue.transitionStatus(CivicIssueStatus.ASSIGNED, now);
        issue.transitionStatus(CivicIssueStatus.IN_PROGRESS, now);
        issue.transitionStatus(CivicIssueStatus.RESOLUTION_SUBMITTED, now);

        assertThrows(NullPointerException.class,
                () -> issue.transitionStatus(CivicIssueStatus.RESOLVED, null));
        issue.transitionStatus(CivicIssueStatus.RESOLVED, now);
        assertEquals(now, issue.getResolvedAt());

        issue.transitionStatus(CivicIssueStatus.REOPENED, now.plusSeconds(60));
        assertNull(issue.getResolvedAt());
    }

    @Test
    void separatesIssueReportFromCivicIssueAndEnforcesLinkingRule() {
        User citizen = persistedUser("citizen@example.com", UserRole.CITIZEN);
        IssueCategory category = new IssueCategory("Water Leakage", "WATER_LEAKAGE", null, null);
        CivicIssue issue = new CivicIssue(
                "CS-2026-0002", "Pipe Leak", "Major pipe leakage near junction",
                category, null, new BigDecimal("12.97"), new BigDecimal("77.59"), null, IssuePriority.CRITICAL
        );

        IssueReport report = new IssueReport(
                citizen, category, "Water gushing out of broken main pipe",
                new BigDecimal("12.9701"), new BigDecimal("77.5902"), "Junction corner"
        );
        assertEquals(IssueReportStatus.SUBMITTED, report.getStatus());
        assertNull(report.getCivicIssue());
        assertThrows(IllegalStateException.class,
                () -> report.transitionStatus(IssueReportStatus.LINKED));

        report.linkToIssue(issue);
        assertEquals(IssueReportStatus.LINKED, report.getStatus());
        assertEquals(issue, report.getCivicIssue());
        report.transitionStatus(IssueReportStatus.ACCEPTED);
        assertThrows(IllegalStateException.class,
                () -> report.transitionStatus(IssueReportStatus.REJECTED));
    }

    @Test
    void enforcesAssignmentAndResolutionRoleAndTemporalInvariants() {
        User citizen = persistedUser("c@example.com", UserRole.CITIZEN);
        User officer = persistedUser("o@example.com", UserRole.DEPARTMENT_OFFICER);
        User worker = persistedUser("w@example.com", UserRole.FIELD_WORKER);
        IssueCategory category = new IssueCategory("Streetlight", "DAMAGED_STREETLIGHT", null, null);
        CivicIssue issue = new CivicIssue(
                "CS-2026-0003", "Broken Streetlight", "Streetlight pole not working since Monday",
                category, null, new BigDecimal("13.0"), new BigDecimal("77.6"), null, IssuePriority.MEDIUM
        );
        Instant t1 = Instant.parse("2026-06-01T08:00:00Z");
        Instant t2 = Instant.parse("2026-06-01T09:00:00Z");
        Instant t3 = Instant.parse("2026-06-01T12:00:00Z");

        assertThrows(IllegalArgumentException.class,
                () -> Assignment.create(issue, citizen, officer, t1, null));
        assertThrows(IllegalArgumentException.class,
                () -> Assignment.create(issue, worker, citizen, t1, null));

        Assignment assignment = Assignment.create(issue, worker, officer, t1, "Bring spare bulb");
        assertEquals(AssignmentStatus.ASSIGNED, assignment.getStatus());
        assertThrows(IllegalArgumentException.class,
                () -> assignment.start(t1.minusSeconds(60)));
        assignment.accept();
        assignment.start(t2);
        assertEquals(AssignmentStatus.IN_PROGRESS, assignment.getStatus());

        // Submitting resolution must NOT auto-resolve the CivicIssue.
        Resolution resolution = Resolution.submit(
                issue, assignment, worker, "Replaced faulty LED module and verified power", t2.plusSeconds(300)
        );
        assertEquals(ResolutionStatus.SUBMITTED, resolution.getStatus());
        assertEquals(CivicIssueStatus.REPORTED, issue.getStatus());

        assertThrows(IllegalArgumentException.class,
                () -> resolution.approve(citizen, t3, "invalid reviewer"));
        assertThrows(IllegalArgumentException.class,
                () -> resolution.reject(officer, t1, "before submitted"));

        resolution.reject(officer, t3, "Light flickers; please inspect wiring");
        assertEquals(ResolutionStatus.REJECTED, resolution.getStatus());
        assertThrows(IllegalStateException.class,
                () -> resolution.approve(officer, t3.plusSeconds(60), "cannot double review"));

        assignment.complete(t3);
        assertEquals(AssignmentStatus.COMPLETED, assignment.getStatus());
    }

    @Test
    void validatesDuplicateSuggestionScoreAndReviewState() {
        User citizen = persistedUser("cit@example.com", UserRole.CITIZEN);
        User officer = persistedUser("off@example.com", UserRole.DEPARTMENT_OFFICER);
        IssueCategory category = new IssueCategory("Garbage", "GARBAGE_ACCUMULATION", null, null);
        CivicIssue issue = new CivicIssue(
                "CS-2026-0004", "Garbage Pile", "Overflowing waste bin near park",
                category, null, new BigDecimal("12.9"), new BigDecimal("77.5"), null, IssuePriority.MEDIUM
        );
        IssueReport report = new IssueReport(
                citizen, category, "Trash pile blocking sidewalk near gate",
                new BigDecimal("12.9001"), new BigDecimal("77.5002"), "Park gate"
        );
        Instant created = Instant.parse("2026-06-02T08:00:00Z");

        assertThrows(IllegalArgumentException.class,
                () -> DuplicateSuggestion.create(report, issue, new BigDecimal("1.5"), created));
        assertThrows(IllegalArgumentException.class,
                () -> DuplicateSuggestion.create(report, issue, new BigDecimal("-0.1"), created));

        DuplicateSuggestion suggestion = DuplicateSuggestion.create(
                report, issue, new BigDecimal("0.9125"), created
        );
        assertEquals(DuplicateSuggestionStatus.PENDING, suggestion.getStatus());
        // Suggestion creation must not silently link the report.
        assertNull(report.getCivicIssue());

        assertThrows(IllegalArgumentException.class,
                () -> suggestion.accept(citizen, created.plusSeconds(60)));
        suggestion.accept(officer, created.plusSeconds(120));
        assertEquals(DuplicateSuggestionStatus.ACCEPTED, suggestion.getStatus());
        // Accepting a suggestion entity alone does not silently alter the report either.
        assertNull(report.getCivicIssue());
    }

    @Test
    void createsAppendOnlyIssueHistory() {
        IssueCategory category = new IssueCategory("Drainage", "DRAINAGE_BLOCKAGE", null, null);
        CivicIssue issue = new CivicIssue(
                "CS-2026-0005", "Blocked Drain", "Stormwater drain clogged with debris",
                category, null, new BigDecimal("12.95"), new BigDecimal("77.62"), null, IssuePriority.HIGH
        );
        Instant now = Instant.parse("2026-06-03T10:00:00Z");
        IssueHistory history = IssueHistory.record(
                issue, null, null, CivicIssueStatus.REPORTED, "Issue created from citizen report", now
        );

        assertNull(history.getActor());
        assertNull(history.getPreviousStatus());
        assertEquals(CivicIssueStatus.REPORTED, history.getNewStatus());
        assertEquals(now, history.getOccurredAt());
        assertThrows(IllegalArgumentException.class,
                () -> IssueHistory.record(issue, null, null, CivicIssueStatus.REPORTED, " ", now));
    }

    private static User persistedUser(String email, UserRole role) {
        User user = new User("Test User", email, DUMMY_HASH, null, role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
