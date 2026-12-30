package com.civicsignal.common.enums;

/**
 * Review status of a {@code DuplicateSuggestion}.
 * A suggestion remains {@code PENDING} until explicitly reviewed by an officer or admin.
 */
public enum DuplicateSuggestionStatus {
    PENDING,
    ACCEPTED,
    REJECTED;

    public boolean isTerminal() {
        return this == ACCEPTED || this == REJECTED;
    }
}
