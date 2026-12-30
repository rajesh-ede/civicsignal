
package com.civicsignal.issue;

import com.civicsignal.issue.dto.IssueHistoryResponse;
import com.civicsignal.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/issues/{issueId}/history")
public class IssueHistoryController {

    private final IssueHistoryService historyService;
    private final CivicIssueService civicIssueService;

    public IssueHistoryController(
            IssueHistoryService historyService,
            CivicIssueService civicIssueService) {
        this.historyService = historyService;
        this.civicIssueService = civicIssueService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<Page<IssueHistoryResponse>> getIssueHistory(
            @PathVariable UUID issueId,
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20, sort = "occurredAt",
                    direction = Sort.Direction.DESC) Pageable pageable) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        // Verify that this user is authorized to access the civic issue.
        civicIssueService.findAuthorizedById(issueId, actorId);

        Page<IssueHistoryResponse> history = historyService
                .findHistoryNewestFirst(issueId, pageable)
                .map(IssueHistoryResponse::from);

        return ResponseEntity.ok(history);
    }
}

