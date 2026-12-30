package com.civicsignal.analytics;

import com.civicsignal.analytics.dto.AnalyticsDashboardResponse;
import com.civicsignal.assignment.AssignmentRepository;
// import com.civicsignal.common.enums.AssignmentStatus;
import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.AssignmentStatus;
import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.IssuePriority;
import com.civicsignal.common.enums.IssueReportStatus;
import com.civicsignal.common.enums.ResolutionStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.issue.CivicIssueRepository;
import com.civicsignal.report.IssueReportRepository;
import com.civicsignal.resolution.ResolutionRepository;
import com.civicsignal.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private final CivicIssueRepository civicIssueRepository;
    private final IssueReportRepository issueReportRepository;
    private final AssignmentRepository assignmentRepository;
    private final ResolutionRepository resolutionRepository;
    private final UserRepository userRepository;

    public AnalyticsService(
            CivicIssueRepository civicIssueRepository,
            IssueReportRepository issueReportRepository,
            AssignmentRepository assignmentRepository,
            ResolutionRepository resolutionRepository,
            UserRepository userRepository) {

        this.civicIssueRepository = civicIssueRepository;
        this.issueReportRepository = issueReportRepository;
        this.assignmentRepository = assignmentRepository;
        this.resolutionRepository = resolutionRepository;
        this.userRepository = userRepository;
    }

    public AnalyticsDashboardResponse getDashboard() {

        return new AnalyticsDashboardResponse(
                civicIssueRepository.count(),
                issueReportRepository.count(),
                assignmentRepository.count(),
                resolutionRepository.count(),
                userRepository.count(),

                buildIssueStatusDistribution(),
                buildIssuePriorityDistribution(),
                buildReportStatusDistribution(),
                buildAssignmentStatusDistribution(),
                buildResolutionStatusDistribution(),
                buildUserRoleDistribution(),
                buildAccountStatusDistribution()
        );
    }

    private Map<String, Long> buildIssueStatusDistribution() {
        Map<String, Long> result = new LinkedHashMap<>();

        for (CivicIssueStatus status : CivicIssueStatus.values()) {
            result.put(status.name(), civicIssueRepository.countByStatus(status));
        }

        return result;
    }

    private Map<String, Long> buildIssuePriorityDistribution() {
        Map<String, Long> result = new LinkedHashMap<>();

        for (IssuePriority priority : IssuePriority.values()) {
            result.put(priority.name(), civicIssueRepository.countByPriority(priority));
        }

        return result;
    }

    private Map<String, Long> buildReportStatusDistribution() {
        Map<String, Long> result = new LinkedHashMap<>();

        for (IssueReportStatus status : IssueReportStatus.values()) {
            result.put(status.name(), issueReportRepository.countByStatus(status));
        }

        return result;
    }

    private Map<String, Long> buildAssignmentStatusDistribution() {
        Map<String, Long> result = new LinkedHashMap<>();

        for (AssignmentStatus status : AssignmentStatus.values()) {
            result.put(status.name(), assignmentRepository.countByStatus(status));
        }

        return result;
    }

    private Map<String, Long> buildResolutionStatusDistribution() {
        Map<String, Long> result = new LinkedHashMap<>();

        for (ResolutionStatus status : ResolutionStatus.values()) {
            result.put(status.name(), resolutionRepository.countByStatus(status));
        }

        return result;
    }

    private Map<String, Long> buildUserRoleDistribution() {
        Map<String, Long> result = new LinkedHashMap<>();

        for (UserRole role : UserRole.values()) {
            result.put(role.name(), userRepository.countByRole(role));
        }

        return result;
    }

    private Map<String, Long> buildAccountStatusDistribution() {
        Map<String, Long> result = new LinkedHashMap<>();

        for (AccountStatus status : AccountStatus.values()) {
            result.put(status.name(), userRepository.countByStatus(status));
        }

        return result;
    }
}

