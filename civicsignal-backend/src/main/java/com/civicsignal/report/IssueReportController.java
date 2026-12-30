
package com.civicsignal.report;

import com.civicsignal.issue.CivicIssue;
import com.civicsignal.issue.CivicIssueService;
import com.civicsignal.report.dto.CreateIssueReportRequest;
import com.civicsignal.report.dto.IssueReportResponse;
import com.civicsignal.report.dto.IssueReportSummaryResponse;
import com.civicsignal.report.dto.UpdateIssueReportRequest;
import com.civicsignal.report.dto.UpdateIssueReportStatusRequest;
import com.civicsignal.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/reports")
public class IssueReportController {

    private final IssueReportService issueReportService;
    private final CivicIssueService civicIssueService;

    public IssueReportController(
            IssueReportService issueReportService,
            CivicIssueService civicIssueService
    ) {
        this.issueReportService = issueReportService;
        this.civicIssueService = civicIssueService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<IssueReportResponse> submitReport(
            @Valid @RequestBody CreateIssueReportRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID citizenId = SecurityUtils.extractAuthenticatedUserId(jwt);

        IssueReport report = issueReportService.submitReport(
                citizenId,
                request.categoryId(),
                request.description(),
                request.latitude(),
                request.longitude(),
                request.locationDescription()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(IssueReportResponse.from(report));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<Page<IssueReportSummaryResponse>> getMyReports(
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {

        UUID citizenId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Page<IssueReportSummaryResponse> reports = issueReportService
                .findByCitizen(citizenId, pageable)
                .map(IssueReportSummaryResponse::from);

        return ResponseEntity.ok(reports);
    }

    // --------------------------------------------------
    // INCOMING CITIZEN REPORTS
    // --------------------------------------------------

    @GetMapping("/incoming")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<Page<IssueReportSummaryResponse>> getIncomingReports(
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Page<IssueReportSummaryResponse> reports = issueReportService
                .findIncomingReports(actorId, pageable)
                .map(IssueReportSummaryResponse::from);

        return ResponseEntity.ok(reports);
    }

    // --------------------------------------------------
    // CONVERT CITIZEN REPORT INTO CIVIC ISSUE
    // --------------------------------------------------

    @PostMapping("/{reportId}/convert")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<IssueReportResponse> convertReportToIssue(
            @PathVariable UUID reportId,
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        CivicIssue issue = issueReportService.convertReportToIssue(
                reportId,
                actorId
        );

        IssueReport linkedReport = issueReportService.findAuthorizedById(
                reportId,
                actorId
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(IssueReportResponse.from(linkedReport));
    }

    // --------------------------------------------------
    // GET REPORT BY ID
    // --------------------------------------------------

    @GetMapping("/{reportId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<IssueReportResponse> getReportById(
            @PathVariable UUID reportId,
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        IssueReport report =
                issueReportService.findAuthorizedById(reportId, actorId);

        return ResponseEntity.ok(IssueReportResponse.from(report));
    }

    // --------------------------------------------------
    // UPDATE OWN REPORT
    // --------------------------------------------------

    @PatchMapping("/{reportId}")
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<IssueReportResponse> updateOwnReport(
            @PathVariable UUID reportId,
            @Valid @RequestBody UpdateIssueReportRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID citizenId = SecurityUtils.extractAuthenticatedUserId(jwt);

        IssueReport report = issueReportService.updateReportDetails(
                reportId,
                citizenId,
                request.description(),
                request.locationDescription()
        );

        return ResponseEntity.ok(IssueReportResponse.from(report));
    }

    // --------------------------------------------------
    // UPDATE REPORT STATUS
    // --------------------------------------------------

    @PatchMapping("/{reportId}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<IssueReportResponse> updateReportStatus(
            @PathVariable UUID reportId,
            @Valid @RequestBody UpdateIssueReportStatusRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        IssueReport report = issueReportService.transitionStatus(
                reportId,
                request.status(),
                actorId
        );

        return ResponseEntity.ok(IssueReportResponse.from(report));
    }

    // --------------------------------------------------
    // LINK REPORT TO EXISTING CIVIC ISSUE
    // --------------------------------------------------

    @PatchMapping("/{reportId}/link/{issueId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<IssueReportResponse> linkReportToIssue(
            @PathVariable UUID reportId,
            @PathVariable UUID issueId,
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        IssueReport report = issueReportService.linkReportToIssue(
                reportId,
                issueId,
                actorId
        );

        return ResponseEntity.ok(IssueReportResponse.from(report));
    }

    // --------------------------------------------------
    // GET REPORTS LINKED TO A CIVIC ISSUE
    // --------------------------------------------------

    @GetMapping("/by-issue/{issueId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<java.util.List<IssueReportResponse>> getReportsByIssue(
            @PathVariable UUID issueId,
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        civicIssueService.findAuthorizedById(issueId, actorId);

        java.util.List<IssueReportResponse> reports = issueReportService
                .findByCivicIssue(issueId)
                .stream()
                .map(IssueReportResponse::from)
                .toList();

        return ResponseEntity.ok(reports);
    }
}
