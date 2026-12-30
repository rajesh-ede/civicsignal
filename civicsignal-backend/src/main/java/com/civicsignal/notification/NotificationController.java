
package com.civicsignal.notification;

import com.civicsignal.notification.dto.NotificationResponse;
import com.civicsignal.notification.dto.UnreadNotificationCountResponse;
import com.civicsignal.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST APIs for the authenticated user's notifications.
 */
@RestController
@RequestMapping("/api/notifications")
@PreAuthorize("isAuthenticated()")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
            NotificationService notificationService
    ) {
        this.notificationService = notificationService;
    }

    /**
     * Returns all notifications belonging to the authenticated user.
     */
    @GetMapping
    public ResponseEntity<Page<NotificationResponse>> getMyNotifications(
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20, sort = "createdAt")
            Pageable pageable
    ) {
        UUID userId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Page<NotificationResponse> response =
                notificationService.getMyNotifications(userId, pageable)
                        .map(NotificationResponse::from);

        return ResponseEntity.ok(response);
    }

    /**
     * Returns unread notifications belonging to the authenticated user.
     */
    @GetMapping("/unread")
    public ResponseEntity<Page<NotificationResponse>> getMyUnreadNotifications(
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20, sort = "createdAt")
            Pageable pageable
    ) {
        UUID userId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Page<NotificationResponse> response =
                notificationService.getMyUnreadNotifications(
                        userId,
                        pageable
                ).map(NotificationResponse::from);

        return ResponseEntity.ok(response);
    }

    /**
     * Returns the unread notification count.
     */
    @GetMapping("/unread/count")
    public ResponseEntity<UnreadNotificationCountResponse> getUnreadCount(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = SecurityUtils.extractAuthenticatedUserId(jwt);

        return ResponseEntity.ok(
                new UnreadNotificationCountResponse(
                        notificationService.getUnreadCount(userId)
                )
        );
    }

    /**
     * Marks one of the authenticated user's notifications as read.
     */
    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<NotificationResponse> markAsRead(
            @PathVariable UUID notificationId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = SecurityUtils.extractAuthenticatedUserId(jwt);

        Notification notification = notificationService.markAsRead(
                notificationId,
                userId
        );

        return ResponseEntity.ok(
                NotificationResponse.from(notification)
        );
    }

    /**
     * Marks all notifications belonging to the authenticated user as read.
     */
    @PatchMapping("/read-all")
    public ResponseEntity<UnreadNotificationCountResponse> markAllAsRead(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = SecurityUtils.extractAuthenticatedUserId(jwt);

        notificationService.markAllAsRead(userId);

        return ResponseEntity.ok(
                new UnreadNotificationCountResponse(
                        notificationService.getUnreadCount(userId)
                )
        );
    }
}

