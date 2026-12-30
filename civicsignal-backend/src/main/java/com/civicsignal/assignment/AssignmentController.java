
package com.civicsignal.assignment;

import com.civicsignal.assignment.dto.AssignmentResponse;
import com.civicsignal.assignment.dto.AssignmentStatusUpdateRequest;
import com.civicsignal.assignment.dto.CreateAssignmentRequest;
import com.civicsignal.common.enums.AssignmentStatus;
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
@RequestMapping("/api")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    // Assign a civic issue to a field worker
    @PostMapping("/issues/{issueId}/assignments")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<AssignmentResponse> createAssignment(
            @PathVariable UUID issueId,
            @Valid @RequestBody CreateAssignmentRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID officerId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Assignment assignment = assignmentService.assignIssue(
                issueId,
                request.fieldWorkerId(),
                officerId,
                null,
                request.notes()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(AssignmentResponse.from(assignment));
    }

    // List assignments for a civic issue
    @GetMapping("/issues/{issueId}/assignments")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<Page<AssignmentResponse>> getIssueAssignments(
            @PathVariable UUID issueId,
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(
                    size = 20,
                    sort = "assignedAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Page<AssignmentResponse> assignments = assignmentService
                .findAuthorizedByIssue(issueId, actorId, pageable)
                .map(AssignmentResponse::from);

        return ResponseEntity.ok(assignments);
    }

    // List all assignments for the authenticated field worker
    @GetMapping("/assignments/my")
    @PreAuthorize("hasRole('FIELD_WORKER')")
    public ResponseEntity<Page<AssignmentResponse>> getMyAssignments(
            @RequestParam(required = false) AssignmentStatus status,
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(
                    size = 20,
                    sort = "assignedAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        UUID workerId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Page<AssignmentResponse> assignments = assignmentService
                .findByWorker(workerId, status, pageable)
                .map(AssignmentResponse::from);

        return ResponseEntity.ok(assignments);
    }

    // Retrieve completed and cancelled assignments for work history
    @GetMapping("/assignments/my/history")
    @PreAuthorize("hasRole('FIELD_WORKER')")
    public ResponseEntity<Page<AssignmentResponse>> getMyWorkHistory(
            @RequestParam(required = false) AssignmentStatus status,
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(
                    size = 10,
                    sort = "assignedAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        UUID workerId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Page<AssignmentResponse> history = assignmentService
                .findWorkHistoryByWorker(workerId, status, pageable)
                .map(AssignmentResponse::from);

        return ResponseEntity.ok(history);
    }

    // Retrieve assignment details
    @GetMapping("/assignments/{assignmentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER', 'FIELD_WORKER')")
    public ResponseEntity<AssignmentResponse> getAssignmentById(
            @PathVariable UUID assignmentId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Assignment assignment =
                assignmentService.findAuthorizedById(assignmentId, actorId);

        return ResponseEntity.ok(AssignmentResponse.from(assignment));
    }

    // Update assignment status through controlled transitions
    @PatchMapping("/assignments/{assignmentId}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER', 'FIELD_WORKER')")
    public ResponseEntity<AssignmentResponse> updateAssignmentStatus(
            @PathVariable UUID assignmentId,
            @Valid @RequestBody AssignmentStatusUpdateRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Assignment assignment;

        switch (request.status()) {

            case ACCEPTED -> assignment =
                    assignmentService.acceptAssignment(
                            assignmentId, actorId
                    );

            case IN_PROGRESS -> assignment =
                    assignmentService.startAssignment(
                            assignmentId, actorId, null
                    );

            case COMPLETED -> assignment =
                    assignmentService.completeAssignment(
                            assignmentId, actorId, null
                    );

            case CANCELLED -> assignment =
                    assignmentService.cancelAssignment(
                            assignmentId, actorId, request.reason()
                    );

            default -> throw new IllegalArgumentException(
                    "Unsupported assignment status transition"
            );
        }

        return ResponseEntity.ok(AssignmentResponse.from(assignment));
    }
}
