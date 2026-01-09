package com.group3.ems.repositories;

/**
 * @author group3
 */

import com.group3.ems.models.Notification;
import com.group3.ems.models.enums.NotificationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class NotificationRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationRepository.class);
    private final Connection connection;

    public NotificationRepository(Connection connection) {
        this.connection = connection;
    }

    public Optional<Notification> findById(long id) {
        String sql = "SELECT * FROM notifications WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapNotification(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find notification {}", id, e);
        }
        return Optional.empty();
    }

    public List<Notification> findAll() {
        String sql = "SELECT * FROM notifications ORDER BY created_at DESC, id DESC";
        return queryNotifications(sql, ps -> {});
    }

    public List<Notification> findByPersonId(long personId) {
        String sql = "SELECT * FROM notifications WHERE recipient_id = ? ORDER BY created_at DESC, id DESC";
        return queryNotifications(sql, ps -> ps.setLong(1, personId));
    }

    public long countUnread(long recipientId) {
        String sql = "SELECT COUNT(*) AS cnt FROM notifications WHERE recipient_id = ? AND is_read = FALSE";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, recipientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("cnt");
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count unread notifications for recipient {}", recipientId, e);
        }
        return 0L;
    }

    public long countCreatedAfter(long recipientId, LocalDateTime ts) {
        String sql = "SELECT COUNT(*) AS cnt FROM notifications WHERE recipient_id = ? AND created_at > ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, recipientId);
            ps.setTimestamp(2, ts != null ? Timestamp.valueOf(ts) : null);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("cnt");
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count notifications after {} for recipient {}", ts, recipientId, e);
        }
        return 0L;
    }

    // Backward-compat (existing code paths)
    public int getUnreadCount(long personId) {
        long v = countUnread(personId);
        return v > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) v;
    }

    public void markAsRead(long notificationId) {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, notificationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to mark notification {} as read", notificationId, e);
            throw new RuntimeException("Could not mark as read", e);
        }
    }

    public int markAllAsRead(long personId) {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE recipient_id = ? AND is_read = FALSE";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, personId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to mark all notifications as read for person {}", personId, e);
            throw new RuntimeException("Could not mark all as read", e);
        }
    }

    public Notification save(Notification notification) {
        String sql = "INSERT INTO notifications (recipient_id, title, message, type, is_read, related_entity_type, related_entity_id) VALUES (?, ?, ?, ?::notification_type, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, notification.getRecipientId());
            ps.setString(2, notification.getTitle());
            ps.setString(3, notification.getMessage());
            ps.setString(4, notification.getType() != null ? notification.getType().name() : NotificationType.INFO.name());
            ps.setBoolean(5, notification.isRead());
            ps.setString(6, notification.getRelatedEntityType());
            ps.setObject(7, notification.getRelatedEntityId());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    notification.setId(keys.getLong(1));
                }
            }
            return notification;
        } catch (SQLException e) {
            LOGGER.error("Failed to insert notification for recipient {}", notification.getRecipientId(), e);
            throw new RuntimeException("Could not insert notification", e);
        }
    }

    public int deleteAllReadForPerson(long personId) {
        String sql = "DELETE FROM notifications WHERE recipient_id = ? AND is_read = TRUE";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, personId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to delete read notifications for person {}", personId, e);
            throw new RuntimeException("Could not delete read notifications", e);
        }
    }

    public void delete(long id) {
        String sql = "DELETE FROM notifications WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to delete notification {}", id, e);
            throw new RuntimeException("Could not delete notification", e);
        }
    }

    private List<Notification> queryNotifications(String sql, ThrowingPreparedStatementConsumer binder) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.accept(ps);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<Notification> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    results.add(mapNotification(rs));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to query notifications", e);
            return List.of();
        }
    }

    private Notification mapNotification(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        long recipientId = rs.getLong("recipient_id");
        String title = rs.getString("title");
        String message = rs.getString("message");
        String typeStr = rs.getString("type");
        NotificationType type = typeStr != null ? NotificationType.valueOf(typeStr.toUpperCase()) : NotificationType.INFO;
        boolean read = rs.getBoolean("is_read");
        LocalDateTime createdAt = rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null;
        String relatedEntityType = rs.getString("related_entity_type");
        Long relatedEntityId = rs.getObject("related_entity_id") != null ? rs.getLong("related_entity_id") : null;
        return new Notification(id, recipientId, title, message, type, read, createdAt, relatedEntityType, relatedEntityId);
    }

    @FunctionalInterface
    private interface ThrowingPreparedStatementConsumer {
        void accept(PreparedStatement ps) throws SQLException;
    }
}

