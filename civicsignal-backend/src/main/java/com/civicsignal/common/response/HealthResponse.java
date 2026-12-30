package com.civicsignal.common.response;

import java.time.Instant;

/**
 * Standard JSON payload returned by the health-check endpoint.
 */
public record HealthResponse(
        String status,
        String service,
        String message,
        Instant timestamp
) {
}
