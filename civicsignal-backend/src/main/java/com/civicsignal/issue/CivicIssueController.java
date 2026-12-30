
package com.civicsignal.issue;

import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.IssuePriority;
import com.civicsignal.issue.dto.AssignIssueDepartmentRequest;
import com.civicsignal.issue.dto.CivicIssueResponse;
import com.civicsignal.issue.dto.CivicIssueSummaryResponse;
import com.civicsignal.issue.dto.CreateCivicIssueRequest;
import com.civicsignal.issue.dto.UpdateCivicIssueRequest;
import com.civicsignal.issue.dto.UpdateIssuePriorityRequest;
import com.civicsignal.issue.dto.UpdateIssueStatusRequest;
import com.civicsignal.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/issues")
public class CivicIssueController {

    private final CivicIssueService civicIssueService;

    public CivicIssueController(CivicIssueService civicIssueService) {
        this.civicIssueService = civicIssueService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<CivicIssueResponse> createIssue(
            @Valid @RequestBody CreateCivicIssueRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        CivicIssue issue = civicIssueService.createIssue(
                request.issueCode(),
                request.title(),
                request.description(),
                request.categoryId(),
                request.departmentId(),
                request.latitude(),
                request.longitude(),
                request.locationDescription(),
                request.priority(),
                actorId
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CivicIssueResponse.from(issue));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<Page<CivicIssueSummaryResponse>> getIssues(
            @RequestParam(required = false) CivicIssueStatus status,
            @RequestParam(required = false) IssuePriority priority,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdFrom,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdTo,
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20, sort = "createdAt",
                    direction = Sort.Direction.DESC) Pageable pageable) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Page<CivicIssueSummaryResponse> issues = civicIssueService
                .findAuthorizedIssues(
                        status, priority, categoryId, departmentId,
                        createdFrom, createdTo, actorId, pageable
                )
                .map(CivicIssueSummaryResponse::from);

        return ResponseEntity.ok(issues);
    }

    @GetMapping("/{issueId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<CivicIssueResponse> getIssueById(
            @PathVariable UUID issueId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        CivicIssue issue =
                civicIssueService.findAuthorizedById(issueId, actorId);

        return ResponseEntity.ok(CivicIssueResponse.from(issue));
    }

    @GetMapping("/code/{issueCode}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<CivicIssueResponse> getIssueByCode(
            @PathVariable String issueCode,
            @AuthenticationPrincipal Jwt jwt) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        CivicIssue issue =
                civicIssueService.findAuthorizedByIssueCode(issueCode, actorId);

        return ResponseEntity.ok(CivicIssueResponse.from(issue));
    }

    @PatchMapping("/{issueId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<CivicIssueResponse> updateIssue(
            @PathVariable UUID issueId,
            @Valid @RequestBody UpdateCivicIssueRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        CivicIssue issue = civicIssueService.updateDetails(
                issueId,
                request.title(),
                request.description(),
                request.locationDescription(),
                actorId
        );

        return ResponseEntity.ok(CivicIssueResponse.from(issue));
    }

    @PatchMapping("/{issueId}/department")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<CivicIssueResponse> assignDepartment(
            @PathVariable UUID issueId,
            @Valid @RequestBody AssignIssueDepartmentRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        CivicIssue issue = civicIssueService.assignDepartment(
                issueId, request.departmentId(), actorId
        );

        return ResponseEntity.ok(CivicIssueResponse.from(issue));
    }

    @PatchMapping("/{issueId}/priority")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<CivicIssueResponse> updatePriority(
            @PathVariable UUID issueId,
            @Valid @RequestBody UpdateIssuePriorityRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        CivicIssue issue = civicIssueService.changePriority(
                issueId, request.priority(), actorId
        );

        return ResponseEntity.ok(CivicIssueResponse.from(issue));
    }

    @PatchMapping("/{issueId}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<CivicIssueResponse> updateStatus(
            @PathVariable UUID issueId,
            @Valid @RequestBody UpdateIssueStatusRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        CivicIssue issue = civicIssueService.transitionStatus(
                issueId, request.status(), actorId, request.reason()
        );

        return ResponseEntity.ok(CivicIssueResponse.from(issue));
    }
}
