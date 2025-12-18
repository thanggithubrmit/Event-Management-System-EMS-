package com.groupX.ems.repositories;

/**
 * @author 13
 */

import com.groupX.ems.models.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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
        String sql = "SELECT * FROM notifications WHERE person_id = ? ORDER BY created_at DESC, id DESC";
        return queryNotifications(sql, ps -> ps.setLong(1, personId));
    }

    public void markAsRead(long notificationId) {
        String sql = "UPDATE notifications SET read = TRUE WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, notificationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to mark notification {} as read", notificationId, e);
            throw new RuntimeException("Could not mark as read", e);
        }
    }

    public Notification save(Notification notification) {
        String sql = "INSERT INTO notifications (person_id, message, read) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, notification.getPersonId());
            ps.setString(2, notification.getMessage());
            ps.setBoolean(3, notification.isRead());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    notification.setId(keys.getLong(1));
                }
            }
            return notification;
        } catch (SQLException e) {
            LOGGER.error("Failed to insert notification for person {}", notification.getPersonId(), e);
            throw new RuntimeException("Could not insert notification", e);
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
        long personId = rs.getLong("person_id");
        String message = rs.getString("message");
        boolean read = rs.getBoolean("read");
        LocalDateTime createdAt = rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null;
        return new Notification(id, personId, message, read, createdAt);
    }

    @FunctionalInterface
    private interface ThrowingPreparedStatementConsumer {
        void accept(PreparedStatement ps) throws SQLException;
    }
}

