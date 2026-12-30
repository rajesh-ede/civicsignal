
package com.civicsignal.report.dto;

import com.civicsignal.common.enums.IssueReportStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for updating a citizen report's workflow status.
 */
public record UpdateIssueReportStatusRequest(
        @NotNull(message = "Report status must not be null")
        IssueReportStatus status
) {
}

