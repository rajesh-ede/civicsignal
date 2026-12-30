
package com.civicsignal.notification;

import com.civicsignal.common.enums.NotificationType;
import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.ResourceNotFoundException;
import com.civicsignal.user.User;
import com.civicsignal.user.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Handles notification creation, retrieval and read status.
 *
 * Users can access and modify only their own notifications.
 */
@Service
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserService userService;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserService userService
    ) {
        this.notificationRepository = notificationRepository;
        this.userService = userService;
    }

    /**
     * Creates a notification for a specified user.
     *
     * Intended for internal application workflow services.
     */
    @Transactional
    public Notification createNotification(
            UUID recipientId,
            NotificationType notificationType,
            String title,
            String message,
            String relatedEntityType,
            UUID relatedEntityId
    ) {
        if (recipientId == null) {
            throw new BusinessRuleViolationException(
                    "Notification recipient ID must not be null"
            );
        }

        User recipient = userService.findById(recipientId);

        Notification notification = new Notification(
                recipient,
                notificationType,
                title,
                message,
                relatedEntityType,
                relatedEntityId
        );

        return notificationRepository.save(notification);
    }

    /**
     * Retrieves all notifications belonging to the authenticated user.
     */
    public Page<Notification> getMyNotifications(
            UUID userId,
            Pageable pageable
    ) {
        validateUserId(userId);
        validatePageable(pageable);

        return notificationRepository.findByUserId(
                userId,
                pageable
        );
    }

    /**
     * Retrieves unread notifications belonging to the authenticated user.
     */
    public Page<Notification> getMyUnreadNotifications(
            UUID userId,
            Pageable pageable
    ) {
        validateUserId(userId);
        validatePageable(pageable);

        return notificationRepository.findByUserIdAndReadAtIsNull(
                userId,
                pageable
        );
    }

    /**
     * Returns the unread notification count for a user.
     */
    public long getUnreadCount(UUID userId) {
        validateUserId(userId);

        return notificationRepository.countByUserIdAndReadAtIsNull(
                userId
        );
    }

    /**
     * Marks one notification as read.
     *
     * The notification must belong to the authenticated user.
     */
    @Transactional
    public Notification markAsRead(
            UUID notificationId,
            UUID userId
    ) {
        validateUserId(userId);

        if (notificationId == null) {
            throw new BusinessRuleViolationException(
                    "Notification ID must not be null"
            );
        }

        Notification notification =
                notificationRepository.findByIdAndUserId(
                        notificationId,
                        userId
                ).orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Notification not found"
                        )
                );

        notification.markAsRead();

        return notificationRepository.save(notification);
    }

    /**
     * Marks every unread notification belonging to the user as read.
     *
     * @return number of notifications updated
     */
    @Transactional
    public int markAllAsRead(UUID userId) {
        validateUserId(userId);

        return notificationRepository.markAllAsReadForUser(
                userId,
                java.time.Instant.now()
        );
    }

    private void validateUserId(UUID userId) {
        if (userId == null) {
            throw new BusinessRuleViolationException(
                    "User ID must not be null"
            );
        }
    }

    private void validatePageable(Pageable pageable) {
        if (pageable == null) {
            throw new BusinessRuleViolationException(
                    "Pagination information must not be null"
            );
        }
    }
}

