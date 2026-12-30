package com.civicsignal.common.response;

import java.time.Instant;

/**
 * Standard JSON error response returned by REST exception handlers and security handlers.
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path
) {
}
