package com.group3.ems.repositories;

/**
 * @author group3
 */

import com.group3.ems.models.Schedule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class ScheduleRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(ScheduleRepository.class);
    private final Connection connection;

    public ScheduleRepository(Connection connection) {
        this.connection = connection;
    }

    public List<Schedule> findAllSchedules() {
        String sql = "SELECT * FROM schedules ORDER BY created_at DESC, id DESC";
        return querySchedules(sql, ps -> {});
    }

    public List<Schedule> findScheduleForAttendee(long attendeeId) {
        String sql = "SELECT * FROM schedules WHERE attendee_id = ? ORDER BY created_at DESC, id DESC";
        return querySchedules(sql, ps -> ps.setLong(1, attendeeId));
    }

    public List<Schedule> findBySessionId(long sessionId) {
        String sql = "SELECT * FROM schedules WHERE session_id = ? ORDER BY created_at DESC, id DESC";
        return querySchedules(sql, ps -> ps.setLong(1, sessionId));
    }

    public List<com.group3.ems.models.Session> findScheduleSessionsForAttendee(long attendeeId) {
        String sql = """
                SELECT s.*
                FROM schedules sch
                JOIN sessions s ON s.id = sch.session_id
                WHERE sch.attendee_id = ?
                ORDER BY s.start_time ASC
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, attendeeId);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<com.group3.ems.models.Session> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    results.add(mapSession(rs));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to load schedule sessions for attendee {}", attendeeId, e);
            return List.of();
        }
    }

    public List<com.group3.ems.models.Session> findScheduleSessionsForPresenter(long presenterId) {
        String sql = """
                SELECT s.*
                FROM session_presenters sp
                JOIN sessions s ON s.id = sp.session_id
                WHERE sp.presenter_id = ?
                ORDER BY s.start_time ASC
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, presenterId);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<com.group3.ems.models.Session> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    results.add(mapSession(rs));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to load schedule sessions for presenter {}", presenterId, e);
            return List.of();
        }
    }

    private List<Schedule> querySchedules(String sql, ThrowingPreparedStatementConsumer binder) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.accept(ps);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<Schedule> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    results.add(mapSchedule(rs));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to query schedules", e);
            return List.of();
        }
    }

    private Schedule mapSchedule(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        long attendeeId = rs.getLong("attendee_id");
        long sessionId = rs.getLong("session_id");
        LocalDateTime createdAt = rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null;
        return new Schedule(id, attendeeId, sessionId, createdAt);
    }

    private com.group3.ems.models.Session mapSession(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        long eventId = rs.getLong("event_id");
        String title = rs.getString("title");
        String description = rs.getString("description");
        LocalDateTime start = rs.getTimestamp("start_time") != null ? rs.getTimestamp("start_time").toLocalDateTime() : null;
        LocalDateTime end = rs.getTimestamp("end_time") != null ? rs.getTimestamp("end_time").toLocalDateTime() : null;
        String venue = rs.getString("venue");
        int capacity = rs.getInt("capacity");
        String statusStr = rs.getString("status");
        com.group3.ems.models.enums.SessionStatus status = statusStr != null
                ? com.group3.ems.models.enums.SessionStatus.valueOf(statusStr.toUpperCase())
                : null;
        java.math.BigDecimal basePrice = rs.getBigDecimal("base_price");
        String materialsNote = rs.getString("materials_note");
        LocalDateTime createdAt = rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null;
        LocalDateTime updatedAt = rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null;
        return new com.group3.ems.models.Session(id, eventId, title, description, start, end, venue, capacity, status, basePrice, materialsNote, createdAt, updatedAt);
    }

    public Schedule createSchedule(Schedule schedule) {
        String sql = "INSERT INTO schedules (attendee_id, session_id, created_at) VALUES (?, ?, ?) RETURNING id";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, schedule.getAttendeeId());
            ps.setLong(2, schedule.getSessionId());
            ps.setTimestamp(3, schedule.getCreatedAt() != null 
                    ? java.sql.Timestamp.valueOf(schedule.getCreatedAt())
                    : java.sql.Timestamp.valueOf(java.time.LocalDateTime.now()));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    schedule.setId(rs.getLong(1));
                }
            }
            return schedule;
        } catch (SQLException e) {
            LOGGER.error("Failed to create schedule", e);
            throw new RuntimeException("Could not create schedule", e);
        }
    }

    public void updateSchedule(Schedule schedule) {
        String sql = "UPDATE schedules SET attendee_id = ?, session_id = ? WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, schedule.getAttendeeId());
            ps.setLong(2, schedule.getSessionId());
            ps.setLong(3, schedule.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to update schedule {}", schedule.getId(), e);
            throw new RuntimeException("Could not update schedule", e);
        }
    }

    public void deleteSchedule(long scheduleId) {
        String sql = "DELETE FROM schedules WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, scheduleId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to delete schedule {}", scheduleId, e);
            throw new RuntimeException("Could not delete schedule", e);
        }
    }

    public Optional<Schedule> findById(long id) {
        String sql = "SELECT * FROM schedules WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapSchedule(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find schedule by id {}", id, e);
        }
        return Optional.empty();
    }

    @FunctionalInterface
    private interface ThrowingPreparedStatementConsumer {
        void accept(PreparedStatement ps) throws SQLException;
    }
}


