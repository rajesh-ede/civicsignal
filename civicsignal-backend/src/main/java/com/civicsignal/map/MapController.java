package com.civicsignal.map;

import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.IssuePriority;
import com.civicsignal.issue.CivicIssueService;
import com.civicsignal.map.dto.MapIssueResponse;
import com.civicsignal.security.SecurityUtils;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/map")
@Validated
public class MapController {

    private final CivicIssueService civicIssueService;

    public MapController(CivicIssueService civicIssueService) {
        this.civicIssueService = civicIssueService;
    }

    @GetMapping("/issues")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPARTMENT_OFFICER')")
    public ResponseEntity<Page<MapIssueResponse>> getMapIssues(

            @RequestParam
            @DecimalMin("-90.0")
            @DecimalMax("90.0")
            BigDecimal minLatitude,

            @RequestParam
            @DecimalMin("-90.0")
            @DecimalMax("90.0")
            BigDecimal maxLatitude,

            @RequestParam
            @DecimalMin("-180.0")
            @DecimalMax("180.0")
            BigDecimal minLongitude,

            @RequestParam
            @DecimalMin("-180.0")
            @DecimalMax("180.0")
            BigDecimal maxLongitude,

            @RequestParam(required = false)
            CivicIssueStatus status,

            @RequestParam(required = false)
            IssuePriority priority,

            @RequestParam(required = false)
            UUID departmentId,

            @AuthenticationPrincipal Jwt jwt,

            @PageableDefault(
                    size = 100,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        UUID actorId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Page<MapIssueResponse> response = civicIssueService
                .findAuthorizedMapIssues(
                        minLatitude,
                        maxLatitude,
                        minLongitude,
                        maxLongitude,
                        status,
                        priority,
                        departmentId,
                        actorId,
                        pageable
                )
                .map(MapIssueResponse::from);

        return ResponseEntity.ok(response);
    }
}

