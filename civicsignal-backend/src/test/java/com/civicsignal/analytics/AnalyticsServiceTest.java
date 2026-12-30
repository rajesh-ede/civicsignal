package com.civicsignal.analytics;


import com.civicsignal.assignment.AssignmentRepository;
import com.civicsignal.common.enums.*;
import com.civicsignal.issue.CivicIssueRepository;
import com.civicsignal.report.IssueReportRepository;
import com.civicsignal.resolution.ResolutionRepository;
import com.civicsignal.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private CivicIssueRepository civicIssueRepository;

    @Mock
    private IssueReportRepository issueReportRepository;

    @Mock
    private AssignmentRepository assignmentRepository;

    @Mock
    private ResolutionRepository resolutionRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AnalyticsService analyticsService;

    @Test
    void returnsDashboardWithCorrectTotalsAndDistributions() {

        when(civicIssueRepository.count()).thenReturn(10L);
        when(issueReportRepository.count()).thenReturn(15L);
        when(assignmentRepository.count()).thenReturn(8L);
        when(resolutionRepository.count()).thenReturn(5L);
        when(userRepository.count()).thenReturn(20L);

        when(civicIssueRepository.countByStatus(any(CivicIssueStatus.class)))
                .thenReturn(2L);

        when(civicIssueRepository.countByPriority(any(IssuePriority.class)))
                .thenReturn(3L);

        when(issueReportRepository.countByStatus(any(IssueReportStatus.class)))
                .thenReturn(4L);

        when(assignmentRepository.countByStatus(any(AssignmentStatus.class)))
                .thenReturn(5L);

        when(resolutionRepository.countByStatus(any(ResolutionStatus.class)))
                .thenReturn(6L);

        when(userRepository.countByRole(any(UserRole.class)))
                .thenReturn(7L);

        when(userRepository.countByStatus(any(AccountStatus.class)))
                .thenReturn(8L);

        var dashboard = analyticsService.getDashboard();

        assertEquals(10L, dashboard.totalCivicIssues());
        assertEquals(15L, dashboard.totalCitizenReports());
        assertEquals(8L, dashboard.totalAssignments());
        assertEquals(5L, dashboard.totalResolutions());
        assertEquals(20L, dashboard.totalUsers());

        assertEquals(CivicIssueStatus.values().length,
                dashboard.issueStatusDistribution().size());

        assertEquals(IssuePriority.values().length,
                dashboard.issuePriorityDistribution().size());

        assertEquals(IssueReportStatus.values().length,
                dashboard.reportStatusDistribution().size());

        assertEquals(AssignmentStatus.values().length,
                dashboard.assignmentStatusDistribution().size());

        assertEquals(ResolutionStatus.values().length,
                dashboard.resolutionStatusDistribution().size());

        assertEquals(UserRole.values().length,
                dashboard.userRoleDistribution().size());

        assertEquals(AccountStatus.values().length,
                dashboard.accountStatusDistribution().size());

        assertEquals(2L,
                dashboard.issueStatusDistribution()
                        .get(CivicIssueStatus.REPORTED.name()));

        assertEquals(3L,
                dashboard.issuePriorityDistribution()
                        .get(IssuePriority.HIGH.name()));

        assertEquals(4L,
                dashboard.reportStatusDistribution()
                        .get(IssueReportStatus.SUBMITTED.name()));
    }
}

