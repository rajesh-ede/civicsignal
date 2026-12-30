
package com.civicsignal.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for user notifications.
 */
public interface NotificationRepository
        extends JpaRepository<Notification, UUID> {

    /**
     * Retrieves all notifications belonging to a user.
     */
    Page<Notification> findByUserId(
            UUID userId,
            Pageable pageable
    );

    /**
     * Retrieves unread notifications belonging to a user.
     */
    Page<Notification> findByUserIdAndReadAtIsNull(
            UUID userId,
            Pageable pageable
    );

    /**
     * Counts unread notifications belonging to a user.
     */
    long countByUserIdAndReadAtIsNull(UUID userId);

    /**
     * Finds a notification only when it belongs to the specified user.
     */
    Optional<Notification> findByIdAndUserId(
            UUID notificationId,
            UUID userId
    );

    /**
     * Marks all unread notifications belonging to a user as read.
     */
    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Query("""
            UPDATE Notification n
            SET n.readAt = :readAt
            WHERE n.user.id = :userId
              AND n.readAt IS NULL
            """)
    int markAllAsReadForUser(
            @Param("userId") UUID userId,
            @Param("readAt") Instant readAt
    );
    void deleteAllByUserId(UUID userId);
}
