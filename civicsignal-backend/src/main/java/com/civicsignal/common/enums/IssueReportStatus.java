package com.civicsignal.common.enums;

import java.util.Set;

/**
 * Lifecycle status of an individual citizen {@code IssueReport}.
 *
 * <p>Intended transitions (enforced in the service layer in later phases):</p>
 * <ul>
 *   <li>{@code SUBMITTED} -&gt; {@code UNDER_REVIEW}, {@code LINKED}, {@code ACCEPTED}, {@code REJECTED}</li>
 *   <li>{@code UNDER_REVIEW} -&gt; {@code LINKED}, {@code ACCEPTED}, {@code REJECTED}</li>
 *   <li>{@code LINKED} -&gt; {@code UNDER_REVIEW}, {@code ACCEPTED}, {@code REJECTED}</li>
 *   <li>{@code ACCEPTED}, {@code REJECTED} -&gt; terminal</li>
 * </ul>
 */
public enum IssueReportStatus {
    SUBMITTED,
    LINKED,
    UNDER_REVIEW,
    ACCEPTED,
    REJECTED;

    public boolean canTransitionTo(IssueReportStatus target) {
        if (target == null || target == this) {
            return false;
        }
        return switch (this) {
            case SUBMITTED -> Set.of(UNDER_REVIEW, LINKED, ACCEPTED, REJECTED).contains(target);
            case UNDER_REVIEW -> Set.of(LINKED, ACCEPTED, REJECTED).contains(target);
            case LINKED -> Set.of(UNDER_REVIEW, ACCEPTED, REJECTED).contains(target);
            case ACCEPTED, REJECTED -> false;
        };
    }
}
