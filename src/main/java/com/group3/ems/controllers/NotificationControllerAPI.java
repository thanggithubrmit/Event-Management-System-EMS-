package com.group3.ems.controllers;

/**
 * Controller API wrapper that resolves current user from LocalStorageUtil,
 * enforces recipient ownership, and delegates to NotificationController.
 *
 * @author group3
 */

import com.group3.ems.models.Notification;
import com.group3.ems.models.enums.Role;
import com.group3.ems.utils.LocalStorageUtil;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public class NotificationControllerAPI {

    private final NotificationController notificationController;

    public NotificationControllerAPI(NotificationController notificationController) {
        this.notificationController = Objects.requireNonNull(notificationController);
    }

    public List<Notification> getNotificationsForCurrentUser() {
        var ctxOpt = LocalStorageUtil.loadCurrentUser();
        if (ctxOpt.isEmpty() || ctxOpt.get().role() == null || ctxOpt.get().role() == Role.VISITOR) {
            return List.of();
        }
        return notificationController.getNotificationsForUser(ctxOpt.get().personId());
    }

    public int getUnreadCountForCurrentUser() {
        var ctxOpt = LocalStorageUtil.loadCurrentUser();
        if (ctxOpt.isEmpty() || ctxOpt.get().role() == null || ctxOpt.get().role() == Role.VISITOR) {
            return 0;
        }
        return notificationController.getUnreadCount(ctxOpt.get().personId());
    }

    public long getNewSinceLastLoginForCurrentUser() {
        var ctxOpt = LocalStorageUtil.loadCurrentUser();
        if (ctxOpt.isEmpty() || ctxOpt.get().role() == null || ctxOpt.get().role() == Role.VISITOR) {
            return 0L;
        }
        long personId = ctxOpt.get().personId();
        LocalDateTime last = LocalStorageUtil.readLastLoginAt().orElse(null);
        if (last == null) {
            return 0L;
        }
        return notificationController.getNewCountSince(personId, last);
    }

    public long getNewCountSince(LocalDateTime since) {
        if (since == null) return 0L;
        var ctxOpt = LocalStorageUtil.loadCurrentUser();
        if (ctxOpt.isEmpty() || ctxOpt.get().role() == null || ctxOpt.get().role() == Role.VISITOR) {
            return 0L;
        }
        long personId = ctxOpt.get().personId();
        return notificationController.getNewCountSince(personId, since);
    }

    public void markAsRead(long notificationId) {
        var ctxOpt = LocalStorageUtil.loadCurrentUser();
        if (ctxOpt.isEmpty() || ctxOpt.get().role() == null || ctxOpt.get().role() == Role.VISITOR) {
            return;
        }
        long personId = ctxOpt.get().personId();
        Notification n = notificationController.getById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));
        if (n.getRecipientId() != personId) {
            throw new IllegalStateException("Access denied");
        }
        notificationController.markAsRead(notificationId, personId);
    }

    public int markAllAsRead() {
        var ctxOpt = LocalStorageUtil.loadCurrentUser();
        if (ctxOpt.isEmpty() || ctxOpt.get().role() == null || ctxOpt.get().role() == Role.VISITOR) {
            return 0;
        }
        long personId = ctxOpt.get().personId();
        return notificationController.markAllAsRead(personId, personId);
    }

    public void deleteNotification(long notificationId) {
        var ctxOpt = LocalStorageUtil.loadCurrentUser();
        if (ctxOpt.isEmpty() || ctxOpt.get().role() == null || ctxOpt.get().role() == Role.VISITOR) {
            return;
        }
        long personId = ctxOpt.get().personId();
        Notification n = notificationController.getById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));
        if (n.getRecipientId() != personId) {
            throw new IllegalStateException("Access denied");
        }
        // Business rule: delete allowed for READ only
        if (!n.isRead()) {
            throw new IllegalStateException("Only read notifications can be deleted");
        }
        notificationController.deleteNotification(notificationId, personId);
    }

    public int deleteAllReadNotifications() {
        var ctxOpt = LocalStorageUtil.loadCurrentUser();
        if (ctxOpt.isEmpty() || ctxOpt.get().role() == null || ctxOpt.get().role() == Role.VISITOR) {
            return 0;
        }
        long personId = ctxOpt.get().personId();
        return notificationController.deleteAllReadNotifications(personId, personId);
    }
}

