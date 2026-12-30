
package com.civicsignal.intelligence;

import com.civicsignal.intelligence.dto.PriorityAssessmentResponse;
import com.civicsignal.security.SecurityUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/issues")
public class PriorityAssessmentController {

    private final PriorityAssessmentService priorityAssessmentService;

    public PriorityAssessmentController(
            PriorityAssessmentService priorityAssessmentService
    ) {
        this.priorityAssessmentService = priorityAssessmentService;
    }

    /**
     * Returns an explainable priority recommendation for a civic issue.
     * Does not modify the stored issue priority.
     */
    @GetMapping("/{issueId}/priority-assessment")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<PriorityAssessmentResponse> assessPriority(
            @PathVariable UUID issueId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        PriorityAssessmentResponse assessment =
                priorityAssessmentService.assessPriority(issueId, actorId);

        return ResponseEntity.ok(assessment);
    }
}

