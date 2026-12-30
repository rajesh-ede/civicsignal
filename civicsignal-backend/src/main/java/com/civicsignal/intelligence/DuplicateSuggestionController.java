
package com.civicsignal.intelligence;

import com.civicsignal.intelligence.dto.DuplicateSuggestionResponse;
import com.civicsignal.issue.CivicIssueService;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class DuplicateSuggestionController {

    private final DuplicateSuggestionService suggestionService;
    private final CivicIssueService civicIssueService;

    public DuplicateSuggestionController(
            DuplicateSuggestionService suggestionService,
            CivicIssueService civicIssueService) {

        this.suggestionService = suggestionService;
        this.civicIssueService = civicIssueService;
    }

    // View duplicate suggestions for a civic issue
    @GetMapping("/issues/{issueId}/duplicate-suggestions")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<List<DuplicateSuggestionResponse>>
            getSuggestionsByIssue(
                    @PathVariable UUID issueId,
                    @AuthenticationPrincipal Jwt jwt) {

        UUID actorId =
                SecurityUtils.extractAuthenticatedUserId(jwt);

        civicIssueService.findAuthorizedById(issueId, actorId);

        List<DuplicateSuggestionResponse> suggestions =
                suggestionService.findByIssue(issueId)
                        .stream()
                        .map(DuplicateSuggestionResponse::from)
                        .toList();

        return ResponseEntity.ok(suggestions);
    }

    // View all pending suggestions - ADMIN only
    @GetMapping("/duplicate-suggestions/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<DuplicateSuggestionResponse>>
            getPendingSuggestions(
                    @PageableDefault(
                            size = 20,
                            sort = "createdAt",
                            direction = Sort.Direction.DESC
                    ) Pageable pageable) {

        Page<DuplicateSuggestionResponse> suggestions =
                suggestionService.findPendingSuggestions(pageable)
                        .map(DuplicateSuggestionResponse::from);

        return ResponseEntity.ok(suggestions);
    }

    // Accept a duplicate suggestion
    @PatchMapping("/duplicate-suggestions/{suggestionId}/accept")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<DuplicateSuggestionResponse> acceptSuggestion(
            @PathVariable UUID suggestionId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID reviewerId =
                SecurityUtils.extractAuthenticatedUserId(jwt);

        DuplicateSuggestion suggestion =
                suggestionService.acceptSuggestion(
                        suggestionId,
                        reviewerId,
                        null
                );

        return ResponseEntity.ok(
                DuplicateSuggestionResponse.from(suggestion)
        );
    }

    // Reject a duplicate suggestion
    @PatchMapping("/duplicate-suggestions/{suggestionId}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<DuplicateSuggestionResponse> rejectSuggestion(
            @PathVariable UUID suggestionId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID reviewerId =
                SecurityUtils.extractAuthenticatedUserId(jwt);

        DuplicateSuggestion suggestion =
                suggestionService.rejectSuggestion(
                        suggestionId,
                        reviewerId,
                        null
                );

        return ResponseEntity.ok(
                DuplicateSuggestionResponse.from(suggestion)
        );
    }
}

