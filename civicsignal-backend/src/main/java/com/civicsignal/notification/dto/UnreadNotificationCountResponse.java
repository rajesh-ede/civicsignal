
package com.civicsignal.notification.dto;

/**
 * API response containing the unread notification count.
 */
public record UnreadNotificationCountResponse(
        long unreadCount
) {
}
