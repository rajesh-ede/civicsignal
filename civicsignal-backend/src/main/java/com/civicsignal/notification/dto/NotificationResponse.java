
package com.civicsignal.notification.dto;

import com.civicsignal.notification.Notification;

import java.time.Instant;
import java.util.UUID;

/**
 * Safe API representation of a notification.
 */
public record NotificationResponse(
        UUID id,
        String notificationType,
        String title,
        String message,
        String relatedEntityType,
        UUID relatedEntityId,
        boolean read,
        Instant readAt,
        Instant createdAt
) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getNotificationType().name(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getRelatedEntityType(),
                notification.getRelatedEntityId(),
                notification.isRead(),
                notification.getReadAt(),
                notification.getCreatedAt()
        );
    }
}

