
package com.civicsignal.intelligence;

import com.civicsignal.intelligence.dto.DuplicateDetectionResponse;
import com.civicsignal.security.SecurityUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST endpoints for detecting potential duplicate civic issues.
 */
@RestController
@RequestMapping("/api/reports")
public class DuplicateDetectionController {

    private final DuplicateDetectionService duplicateDetectionService;

    public DuplicateDetectionController(
            DuplicateDetectionService duplicateDetectionService
    ) {
        this.duplicateDetectionService = duplicateDetectionService;
    }

    /**
     * Detects potential duplicate civic issues for a citizen report.
     * The report owner or an administrator can trigger detection.
     */
    @PostMapping("/{reportId}/duplicate-detection")
    @PreAuthorize("hasAnyRole('CITIZEN', 'ADMIN')")
    public ResponseEntity<DuplicateDetectionResponse> detectDuplicates(
            @PathVariable UUID reportId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        DuplicateDetectionResponse response =
                duplicateDetectionService.detectDuplicates(
                        reportId,
                        actorId
                );

        return ResponseEntity.ok(response);
    }
}

