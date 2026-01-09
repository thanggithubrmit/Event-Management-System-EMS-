package com.group3.ems.controllers;

/**
 * @author group3
 */

import com.group3.ems.models.Notification;
import com.group3.ems.services.NotificationService;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.time.LocalDateTime;

public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = Objects.requireNonNull(notificationService);
    }

    public List<Notification> getNotificationsForUser(long personId) {
        return notificationService.findByPersonId(personId);
    }

    public int getUnreadCount(long personId) {
        long v = notificationService.getUnreadCount(personId);
        return v > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) v;
    }

    public long getNewCountSince(long personId, LocalDateTime lastLoginAt) {
        return notificationService.getNewSince(personId, Optional.ofNullable(lastLoginAt));
    }

    public Optional<Notification> getById(long notificationId) {
        return notificationService.findById(notificationId);
    }

    public void markAsRead(long notificationId, long actorPersonId) {
        notificationService.markAsRead(notificationId, actorPersonId);
    }

    public int markAllAsRead(long personId, long actorPersonId) {
        return notificationService.markAllAsRead(personId, actorPersonId);
    }

    public void deleteNotification(long notificationId, long actorPersonId) {
        notificationService.delete(notificationId, actorPersonId);
    }

    public int deleteAllReadNotifications(long personId, long actorPersonId) {
        return notificationService.deleteAllReadNotifications(personId, actorPersonId);
    }
}

