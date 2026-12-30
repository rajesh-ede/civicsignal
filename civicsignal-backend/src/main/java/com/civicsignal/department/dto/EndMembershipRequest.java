package com.civicsignal.department.dto;

import java.time.Instant;

/**
 * Optional request body when ending an active department membership.
 */
public record EndMembershipRequest(
        Instant endedAt
) {
}
