package com.group3.ems.repositories;

/**
 * @author group3
 */

import com.group3.ems.models.EventImage;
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

public class EventImageRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(EventImageRepository.class);
    private final Connection connection;

    public EventImageRepository(Connection connection) {
        this.connection = connection;
    }

    public EventImage save(EventImage image) {
        if (image.getId() > 0) {
            return update(image);
        }
        return create(image);
    }

    public EventImage create(EventImage image) {
        String sql = """
                INSERT INTO event_images (event_id, image_data, description, is_primary, uploaded_at)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, image.getEventId());
            ps.setBytes(2, image.getImageData());
            ps.setString(3, image.getDescription());
            ps.setBoolean(4, image.isPrimary());
            ps.setTimestamp(5, image.getUploadedAt() != null 
                    ? java.sql.Timestamp.valueOf(image.getUploadedAt())
                    : java.sql.Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    image.setId(keys.getLong(1));
                }
            }
            return image;
        } catch (SQLException e) {
            LOGGER.error("Failed to create event image for event {}", image.getEventId(), e);
            throw new RuntimeException("Could not create event image", e);
        }
    }

    public EventImage update(EventImage image) {
        String sql = """
                UPDATE event_images
                SET event_id = ?,
                    image_data = ?,
                    description = ?,
                    is_primary = ?,
                    uploaded_at = ?
                WHERE id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, image.getEventId());
            ps.setBytes(2, image.getImageData());
            ps.setString(3, image.getDescription());
            ps.setBoolean(4, image.isPrimary());
            ps.setTimestamp(5, image.getUploadedAt() != null 
                    ? java.sql.Timestamp.valueOf(image.getUploadedAt())
                    : java.sql.Timestamp.valueOf(LocalDateTime.now()));
            ps.setLong(6, image.getId());
            ps.executeUpdate();
            return image;
        } catch (SQLException e) {
            LOGGER.error("Failed to update event image {}", image.getId(), e);
            throw new RuntimeException("Could not update event image", e);
        }
    }

    public Optional<EventImage> findById(long id) {
        String sql = "SELECT * FROM event_images WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapEventImage(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find event image {}", id, e);
        }
        return Optional.empty();
    }

    public List<EventImage> findByEventId(long eventId) {
        String sql = "SELECT * FROM event_images WHERE event_id = ? ORDER BY is_primary DESC, uploaded_at DESC";
        return queryEventImages(sql, ps -> ps.setLong(1, eventId));
    }

    public Optional<EventImage> findPrimaryImage(long eventId) {
        String sql = "SELECT * FROM event_images WHERE event_id = ? AND is_primary = TRUE ORDER BY uploaded_at DESC LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapEventImage(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find primary image for event {}", eventId, e);
        }
        return Optional.empty();
    }

    public Optional<EventImage> findLatestImage(long eventId) {
        String sql = "SELECT * FROM event_images WHERE event_id = ? ORDER BY uploaded_at DESC LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapEventImage(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find latest image for event {}", eventId, e);
        }
        return Optional.empty();
    }

    public void delete(long imageId) {
        String sql = "DELETE FROM event_images WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, imageId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to delete event image {}", imageId, e);
            throw new RuntimeException("Could not delete event image", e);
        }
    }

    public void deleteByEventId(long eventId) {
        String sql = "DELETE FROM event_images WHERE event_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to delete event images for event {}", eventId, e);
            throw new RuntimeException("Could not delete event images", e);
        }
    }

    public void setAsPrimary(long imageId, long eventId) {
        String sql = """
                BEGIN;
                UPDATE event_images SET is_primary = FALSE WHERE event_id = ? AND id != ?;
                UPDATE event_images SET is_primary = TRUE WHERE id = ?;
                COMMIT;
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            ps.setLong(2, imageId);
            ps.setLong(3, imageId);
            // Note: PostgreSQL doesn't support multiple statements in one PreparedStatement like this
            // Need to use separate statements or use Connection.setAutoCommit(false)
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement unmarkPs = connection.prepareStatement(
                        "UPDATE event_images SET is_primary = FALSE WHERE event_id = ? AND id != ?")) {
                    unmarkPs.setLong(1, eventId);
                    unmarkPs.setLong(2, imageId);
                    unmarkPs.executeUpdate();
                }
                try (PreparedStatement markPs = connection.prepareStatement(
                        "UPDATE event_images SET is_primary = TRUE WHERE id = ?")) {
                    markPs.setLong(1, imageId);
                    markPs.executeUpdate();
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to set image {} as primary for event {}", imageId, eventId, e);
            throw new RuntimeException("Could not set primary image", e);
        }
    }

    private List<EventImage> queryEventImages(String sql, ThrowingPreparedStatementConsumer binder) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.accept(ps);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<EventImage> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    results.add(mapEventImage(rs));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to query event images", e);
            return List.of();
        }
    }

    private EventImage mapEventImage(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        long eventId = rs.getLong("event_id");
        byte[] imageData = rs.getBytes("image_data");
        String description = rs.getString("description");
        boolean isPrimary = rs.getBoolean("is_primary");
        LocalDateTime uploadedAt = rs.getTimestamp("uploaded_at") != null
                ? rs.getTimestamp("uploaded_at").toLocalDateTime()
                : null;
        return new EventImage(id, eventId, imageData, description, isPrimary, uploadedAt);
    }

    @FunctionalInterface
    private interface ThrowingPreparedStatementConsumer {
        void accept(PreparedStatement ps) throws SQLException;
    }
}

