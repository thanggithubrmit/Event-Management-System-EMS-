package com.groupX.ems.repositories;

/**
 * @author 13
 */

import com.groupX.ems.models.Session;
import com.groupX.ems.models.enums.SessionStatus;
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

public class SessionRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(SessionRepository.class);
    private final Connection connection;

    public SessionRepository(Connection connection) {
        this.connection = connection;
    }

    public Session createSession(Session session) {
        String sql = """
                INSERT INTO sessions (event_id, title, description, start_time, end_time, venue, capacity, status, materials_note)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?::session_status, ?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindSession(ps, session, false);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    session.setId(keys.getLong(1));
                }
            }
            return session;
        } catch (SQLException e) {
            LOGGER.error("Failed to create session {}", session != null ? session.getTitle() : null, e);
            throw new RuntimeException("Could not create session", e);
        }
    }

    public Session updateSession(Session session) {
        String sql = """
                UPDATE sessions
                SET event_id = ?,
                    title = ?,
                    description = ?,
                    start_time = ?,
                    end_time = ?,
                    venue = ?,
                    capacity = ?,
                    status = ?::session_status,
                    materials_note = ?,
                    updated_at = NOW()
                WHERE id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindSession(ps, session, true);
            ps.executeUpdate();
            return session;
        } catch (SQLException e) {
            LOGGER.error("Failed to update session {}", session != null ? session.getId() : null, e);
            throw new RuntimeException("Could not update session", e);
        }
    }

    public void deleteSession(long sessionId) {
        String sql = "DELETE FROM sessions WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to delete session {}", sessionId, e);
            throw new RuntimeException("Could not delete session", e);
        }
    }

    public Optional<Session> findById(long id) {
        String sql = "SELECT * FROM sessions WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapSession(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find session {}", id, e);
        }
        return Optional.empty();
    }

    public List<Session> findAll() {
        String sql = "SELECT * FROM sessions ORDER BY start_time ASC";
        return querySessions(sql, ps -> {});
    }

    public long countActive() {
        String sql = """
                SELECT COUNT(*)
                FROM sessions s
                WHERE s.status IN ('SCHEDULED','ONGOING')
                  AND s.end_time >= NOW()
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            LOGGER.error("Failed to count active sessions", e);
            return 0L;
        }
    }

    public List<Session> findByEventId(long eventId) {
        String sql = "SELECT * FROM sessions WHERE event_id = ? ORDER BY start_time ASC";
        return querySessions(sql, ps -> ps.setLong(1, eventId));
    }

    public void deleteByIds(List<Long> sessionIds) {
        if (sessionIds == null || sessionIds.isEmpty()) {
            return;
        }
        String sql = "DELETE FROM sessions WHERE id = ANY (?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setArray(1, connection.createArrayOf("bigint", sessionIds.toArray()));
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to delete sessions by ids {}", sessionIds, e);
            throw new RuntimeException("Could not delete sessions", e);
        }
    }

    public List<Session> findByAttendee(long attendeeId) {
        String sql = """
                SELECT s.*
                FROM schedules sch
                JOIN sessions s ON s.id = sch.session_id
                WHERE sch.attendee_id = ?
                ORDER BY s.start_time ASC
                """;
        return querySessions(sql, ps -> ps.setLong(1, attendeeId));
    }

    public List<Session> findByPresenter(long presenterId) {
        String sql = """
                SELECT s.*
                FROM session_presenters sp
                JOIN sessions s ON s.id = sp.session_id
                WHERE sp.presenter_id = ?
                ORDER BY s.start_time ASC
                """;
        return querySessions(sql, ps -> ps.setLong(1, presenterId));
    }

    public void assignPresenterToSession(long sessionId, long presenterId) {
        String sql = "INSERT INTO session_presenters (session_id, presenter_id) VALUES (?, ?) ON CONFLICT DO NOTHING";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            ps.setLong(2, presenterId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to assign presenter {} to session {}", presenterId, sessionId, e);
            throw new RuntimeException("Could not assign presenter to session", e);
        }
    }

    public void removePresenterFromSession(long sessionId, long presenterId) {
        String sql = "DELETE FROM session_presenters WHERE session_id = ? AND presenter_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            ps.setLong(2, presenterId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to remove presenter {} from session {}", presenterId, sessionId, e);
            throw new RuntimeException("Could not remove presenter from session", e);
        }
    }

    public void updateSessionSchedule(long sessionId, LocalDateTime start, LocalDateTime end, String venue, int capacity) {
        String sql = """
                UPDATE sessions
                SET start_time = ?,
                    end_time = ?,
                    venue = ?,
                    capacity = ?,
                    updated_at = NOW()
                WHERE id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setObject(1, start);
            ps.setObject(2, end);
            ps.setString(3, venue);
            ps.setInt(4, capacity);
            ps.setLong(5, sessionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to update schedule for session {}", sessionId, e);
            throw new RuntimeException("Could not update session schedule", e);
        }
    }

    public boolean hasAttendeeConflict(long attendeeId, LocalDateTime start, LocalDateTime end) {
        String sql = """
                SELECT EXISTS(
                    SELECT 1
                    FROM schedules sch
                    JOIN sessions s ON s.id = sch.session_id
                    WHERE sch.attendee_id = ?
                      AND s.start_time < ?
                      AND s.end_time > ?
                )
                """;
        return queryExists(sql, ps -> {
            ps.setLong(1, attendeeId);
            ps.setObject(2, end);
            ps.setObject(3, start);
        });
    }

    public boolean hasPresenterConflict(long presenterId, LocalDateTime start, LocalDateTime end) {
        String sql = """
                SELECT EXISTS(
                    SELECT 1
                    FROM session_presenters sp
                    JOIN sessions s ON s.id = sp.session_id
                    WHERE sp.presenter_id = ?
                      AND s.start_time < ?
                      AND s.end_time > ?
                )
                """;
        return queryExists(sql, ps -> {
            ps.setLong(1, presenterId);
            ps.setObject(2, end);
            ps.setObject(3, start);
        });
    }

    // Backward-compat: existing skeleton methods
    public Session save(Session session) {
        if (session.getId() <= 0) {
            return createSession(session);
        }
        return updateSession(session);
    }

    public void delete(long id) {
        deleteSession(id);
    }

    private void bindSession(PreparedStatement ps, Session session, boolean includeId) throws SQLException {
        ps.setLong(1, session.getEventId());
        ps.setString(2, session.getTitle());
        ps.setString(3, session.getDescription());
        ps.setObject(4, session.getStartTime());
        ps.setObject(5, session.getEndTime());
        ps.setString(6, session.getVenue());
        ps.setInt(7, session.getCapacity());
        SessionStatus status = session.getStatus() != null ? session.getStatus() : SessionStatus.SCHEDULED;
        ps.setString(8, status.name());
        ps.setString(9, session.getMaterialsNote());
        if (includeId) {
            ps.setLong(10, session.getId());
        }
    }

    private Session mapSession(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        long eventId = rs.getLong("event_id");
        String title = rs.getString("title");
        String description = rs.getString("description");
        LocalDateTime start = rs.getTimestamp("start_time") != null ? rs.getTimestamp("start_time").toLocalDateTime() : null;
        LocalDateTime end = rs.getTimestamp("end_time") != null ? rs.getTimestamp("end_time").toLocalDateTime() : null;
        String venue = rs.getString("venue");
        int capacity = rs.getInt("capacity");
        String statusStr = rs.getString("status");
        SessionStatus status = statusStr != null ? SessionStatus.valueOf(statusStr.toUpperCase()) : null;
        String materialsNote = rs.getString("materials_note");
        LocalDateTime createdAt = rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null;
        LocalDateTime updatedAt = rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null;
        return new Session(id, eventId, title, description, start, end, venue, capacity, status, materialsNote, createdAt, updatedAt);
    }

    private List<Session> querySessions(String sql, ThrowingPreparedStatementConsumer binder) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.accept(ps);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<Session> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    results.add(mapSession(rs));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to query sessions", e);
            return List.of();
        }
    }

    private boolean queryExists(String sql, ThrowingPreparedStatementConsumer binder) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.accept(ps);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBoolean(1);
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to evaluate exists query", e);
        }
        return false;
    }

    @FunctionalInterface
    private interface ThrowingPreparedStatementConsumer {
        void accept(PreparedStatement ps) throws SQLException;
    }
}

