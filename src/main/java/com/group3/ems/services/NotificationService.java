package com.group3.ems.services;

import com.group3.ems.models.Notification;
import com.group3.ems.models.enums.NotificationType;
import com.group3.ems.repositories.NotificationRepository;
import com.group3.ems.utils.AuditActions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.time.LocalDateTime;

/**
 * @author group3
 */
public class NotificationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final AuditLogService auditLogService;

    public NotificationService(NotificationRepository notificationRepository, AuditLogService auditLogService) {
        this.notificationRepository = Objects.requireNonNull(notificationRepository);
        this.auditLogService = Objects.requireNonNull(auditLogService);
    }

    public Optional<Notification> findById(long id) {
        return notificationRepository.findById(id);
    }

    public List<Notification> findByPersonId(long personId) {
        return notificationRepository.findByPersonId(personId);
    }

    public Notification save(Notification notification) {
        return notificationRepository.save(notification);
    }

    // =========================================================
    // Phase 1 helpers
    // =========================================================

    /**
     * Create a single notification. Must never throw to the caller (non-blocking).
     * Every successful creation is audit-logged.
     */
    public Notification createNotification(long recipientId,
                                          String title,
                                          String message,
                                          NotificationType type,
                                          String relatedEntityType,
                                          Long relatedEntityId,
                                          long actorPersonId) {
        try {
            Notification n = new Notification();
            n.setRecipientId(recipientId);
            n.setTitle(title != null ? title : "");
            n.setMessage(message != null ? message : "");
            n.setType(type != null ? type : NotificationType.INFO);
            n.setRead(false);
            n.setRelatedEntityType(relatedEntityType);
            n.setRelatedEntityId(relatedEntityId);

            Notification created = notificationRepository.save(n);
            try {
                auditLogService.logAction(
                        actorPersonId,
                        AuditActions.NOTIFICATION_CREATED,
                        "NOTIFICATION",
                        created.getId(),
                        Map.of(
                                "recipientId", recipientId,
                                "type", created.getType() != null ? created.getType().name() : NotificationType.INFO.name(),
                                "title", created.getTitle() != null ? created.getTitle() : "",
                                "relatedEntityType", created.getRelatedEntityType() != null ? created.getRelatedEntityType() : "",
                                "relatedEntityId", created.getRelatedEntityId() != null ? created.getRelatedEntityId() : ""
                        )
                );
            } catch (Exception auditEx) {
                // Non-blocking: audit logging should not break the workflow
                LOGGER.warn("Failed to audit log notification creation for notification {}", created.getId(), auditEx);
            }
            return created;
        } catch (Exception e) {
            // Must not rollback caller's workflow
            LOGGER.warn("Failed to create notification for recipient {}", recipientId, e);
            return null;
        }
    }

    /**
     * Create multiple notifications. Must never throw to the caller (non-blocking).
     */
    public void createNotifications(List<Long> recipientIds,
                                    String title,
                                    String message,
                                    NotificationType type,
                                    String relatedEntityType,
                                    Long relatedEntityId,
                                    long actorPersonId) {
        if (recipientIds == null || recipientIds.isEmpty()) return;
        for (Long id : recipientIds) {
            if (id == null || id <= 0) continue;
            createNotification(id, title, message, type, relatedEntityType, relatedEntityId, actorPersonId);
        }
    }

    public long getUnreadCount(long recipientId) {
        return notificationRepository.countUnread(recipientId);
    }

    public long getNewSince(long recipientId, Optional<LocalDateTime> lastLoginAt) {
        if (lastLoginAt == null || lastLoginAt.isEmpty()) {
            return 0L;
        }
        return notificationRepository.countCreatedAfter(recipientId, lastLoginAt.get());
    }

    public int markAllAsRead(long personId, long actorPersonId) {
        int updated = notificationRepository.markAllAsRead(personId);
        try {
            auditLogService.logAction(
                    actorPersonId,
                    AuditActions.NOTIFICATION_MARKED_READ,
                    "NOTIFICATION",
                    null,
                    Map.of("personId", personId, "count", updated)
            );
        } catch (Exception auditEx) {
            LOGGER.warn("Failed to audit log markAllAsRead for person {}", personId, auditEx);
        }
        return updated;
    }

    public void markAsRead(long notificationId, long actorPersonId) {
        notificationRepository.markAsRead(notificationId);
        try {
            auditLogService.logAction(
                    actorPersonId,
                    AuditActions.NOTIFICATION_MARKED_READ,
                    "NOTIFICATION",
                    notificationId,
                    Map.of("notificationId", notificationId)
            );
        } catch (Exception auditEx) {
            LOGGER.warn("Failed to audit log markAsRead for notification {}", notificationId, auditEx);
        }
    }

    public void delete(long notificationId, long actorPersonId) {
        notificationRepository.delete(notificationId);
        try {
            auditLogService.logAction(
                    actorPersonId,
                    AuditActions.NOTIFICATION_DELETED,
                    "NOTIFICATION",
                    notificationId,
                    Map.of("notificationId", notificationId)
            );
        } catch (Exception auditEx) {
            LOGGER.warn("Failed to audit log delete notification {}", notificationId, auditEx);
        }
    }

    public int deleteAllReadNotifications(long personId, long actorPersonId) {
        int deleted = notificationRepository.deleteAllReadForPerson(personId);
        try {
            auditLogService.logAction(
                    actorPersonId,
                    AuditActions.NOTIFICATION_DELETED,
                    "NOTIFICATION",
                    null,
                    Map.of("personId", personId, "deletedCount", deleted, "scope", "READ_ONLY")
            );
        } catch (Exception auditEx) {
            LOGGER.warn("Failed to audit log deleteAllReadNotifications for person {}", personId, auditEx);
        }
        return deleted;
    }
}

