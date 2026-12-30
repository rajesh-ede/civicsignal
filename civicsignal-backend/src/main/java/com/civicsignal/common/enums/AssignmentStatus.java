package com.civicsignal.common.enums;

import java.util.Set;

/**
 * Lifecycle status of a work {@code Assignment}.
 *
 * <p>Intended transitions:</p>
 * <ul>
 *   <li>{@code ASSIGNED} -&gt; {@code ACCEPTED}, {@code IN_PROGRESS}, {@code CANCELLED}</li>
 *   <li>{@code ACCEPTED} -&gt; {@code IN_PROGRESS}, {@code CANCELLED}</li>
 *   <li>{@code IN_PROGRESS} -&gt; {@code COMPLETED}, {@code CANCELLED}</li>
 *   <li>{@code COMPLETED}, {@code CANCELLED} -&gt; terminal</li>
 * </ul>
 */
public enum AssignmentStatus {
    ASSIGNED,
    ACCEPTED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    public boolean canTransitionTo(AssignmentStatus target) {
        if (target == null || target == this) {
            return false;
        }
        return switch (this) {
            case ASSIGNED -> Set.of(ACCEPTED, IN_PROGRESS, CANCELLED).contains(target);
            case ACCEPTED -> Set.of(IN_PROGRESS, CANCELLED).contains(target);
            case IN_PROGRESS -> Set.of(COMPLETED, CANCELLED).contains(target);
            case COMPLETED, CANCELLED -> false;
        };
    }
}
