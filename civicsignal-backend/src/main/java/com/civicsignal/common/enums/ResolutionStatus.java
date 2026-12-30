package com.civicsignal.common.enums;

/**
 * Lifecycle status of a {@code Resolution} attempt submitted by a field worker.
 * Only {@code SUBMITTED} attempts may be reviewed ({@code APPROVED} or {@code REJECTED})
 * by a department officer or administrator.
 */
public enum ResolutionStatus {
    SUBMITTED,
    APPROVED,
    REJECTED;

    public boolean isTerminal() {
        return this == APPROVED || this == REJECTED;
    }
}
