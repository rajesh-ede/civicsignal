
package com.civicsignal.resolution;

import com.civicsignal.assignment.AssignmentService;
import com.civicsignal.resolution.dto.ResolutionResponse;
import com.civicsignal.resolution.dto.ReviewResolutionRequest;
import com.civicsignal.resolution.dto.SubmitResolutionRequest;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ResolutionController {

    private final ResolutionService resolutionService;
    private final AssignmentService assignmentService;

    public ResolutionController(
            ResolutionService resolutionService,
            AssignmentService assignmentService) {
        this.resolutionService = resolutionService;
        this.assignmentService = assignmentService;
    }

    @PostMapping("/assignments/{assignmentId}/resolutions")
    @PreAuthorize("hasRole('FIELD_WORKER')")
    public ResponseEntity<ResolutionResponse> submitResolution(
            @PathVariable UUID assignmentId,
            @Valid @RequestBody SubmitResolutionRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID workerId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Resolution resolution = resolutionService.submitResolution(
                assignmentId,
                workerId,
                request.workDescription(),
                null
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResolutionResponse.from(resolution));
    }

    @GetMapping("/assignments/{assignmentId}/resolutions")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER', 'FIELD_WORKER')")
    public ResponseEntity<List<ResolutionResponse>> getAssignmentResolutions(
            @PathVariable UUID assignmentId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        assignmentService.findAuthorizedById(assignmentId, actorId);

        List<ResolutionResponse> resolutions = resolutionService
                .findByAssignment(assignmentId)
                .stream()
                .map(ResolutionResponse::from)
                .toList();

        return ResponseEntity.ok(resolutions);
    }

    @GetMapping("/issues/{issueId}/resolutions")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<Page<ResolutionResponse>> getIssueResolutions(
            @PathVariable UUID issueId,
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(
                    size = 20,
                    sort = "submittedAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Page<ResolutionResponse> resolutions = resolutionService
                .findAuthorizedByIssue(issueId, actorId, pageable)
                .map(ResolutionResponse::from);

        return ResponseEntity.ok(resolutions);
    }

    @GetMapping("/resolutions/{resolutionId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER', 'FIELD_WORKER')")
    public ResponseEntity<ResolutionResponse> getResolutionById(
            @PathVariable UUID resolutionId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Resolution resolution =
                resolutionService.findAuthorizedById(resolutionId, actorId);

        return ResponseEntity.ok(ResolutionResponse.from(resolution));
    }

    @PatchMapping("/resolutions/{resolutionId}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<ResolutionResponse> approveResolution(
            @PathVariable UUID resolutionId,
            @Valid @RequestBody ReviewResolutionRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID officerId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Resolution resolution = resolutionService.approveResolution(
                resolutionId,
                officerId,
                null,
                request.remarks()
        );

        return ResponseEntity.ok(ResolutionResponse.from(resolution));
    }

    @PatchMapping("/resolutions/{resolutionId}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<ResolutionResponse> rejectResolution(
            @PathVariable UUID resolutionId,
            @Valid @RequestBody ReviewResolutionRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID officerId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Resolution resolution = resolutionService.rejectResolution(
                resolutionId,
                officerId,
                null,
                request.remarks()
        );

        return ResponseEntity.ok(ResolutionResponse.from(resolution));
    }
}


