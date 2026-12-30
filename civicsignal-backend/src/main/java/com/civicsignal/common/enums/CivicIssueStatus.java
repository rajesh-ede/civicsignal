package com.civicsignal.common.enums;

import java.util.Set;

/**
 * Lifecycle status of a {@code CivicIssue}.
 *
 * <p>Intended transitions (enforced in the service layer in later phases):</p>
 * <ul>
 *   <li>{@code REPORTED} -&gt; {@code UNDER_REVIEW}, {@code ASSIGNED}, {@code REJECTED}</li>
 *   <li>{@code UNDER_REVIEW} -&gt; {@code ASSIGNED}, {@code REJECTED}</li>
 *   <li>{@code ASSIGNED} -&gt; {@code IN_PROGRESS}, {@code UNDER_REVIEW}, {@code REJECTED}</li>
 *   <li>{@code IN_PROGRESS} -&gt; {@code RESOLUTION_SUBMITTED}, {@code ASSIGNED}</li>
 *   <li>{@code RESOLUTION_SUBMITTED} -&gt; {@code RESOLVED}, {@code IN_PROGRESS}</li>
 *   <li>{@code RESOLVED} -&gt; {@code REOPENED}</li>
 *   <li>{@code REOPENED} -&gt; {@code UNDER_REVIEW}, {@code ASSIGNED}, {@code REJECTED}</li>
 *   <li>{@code REJECTED} -&gt; terminal (unless reopened by explicit future policy)</li>
 * </ul>
 */
public enum CivicIssueStatus {
    REPORTED,
    UNDER_REVIEW,
    ASSIGNED,
    IN_PROGRESS,
    RESOLUTION_SUBMITTED,
    RESOLVED,
    REJECTED,
    REOPENED;

    public boolean canTransitionTo(CivicIssueStatus target) {
        if (target == null || target == this) {
            return false;
        }
        return allowedNextStatuses().contains(target);
    }

    public Set<CivicIssueStatus> allowedNextStatuses() {
        return switch (this) {
            case REPORTED -> Set.of(UNDER_REVIEW, ASSIGNED, REJECTED);
            case UNDER_REVIEW -> Set.of(ASSIGNED, REJECTED);
            case ASSIGNED -> Set.of(IN_PROGRESS, UNDER_REVIEW, REJECTED);
            case IN_PROGRESS -> Set.of(RESOLUTION_SUBMITTED, ASSIGNED);
            case RESOLUTION_SUBMITTED -> Set.of(RESOLVED, IN_PROGRESS);
            case RESOLVED -> Set.of(REOPENED);
            case REOPENED -> Set.of(UNDER_REVIEW, ASSIGNED, REJECTED);
            case REJECTED -> Set.of();
        };
    }
}
