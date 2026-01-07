package com.group3.ems.repositories;

/**
 * @author group3
 */

import com.group3.ems.models.Session;
import com.group3.ems.models.enums.SessionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.ArrayList;

public class SessionRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(SessionRepository.class);
    private final Connection connection;

    public SessionRepository(Connection connection) {
        this.connection = connection;
    }

    public long countAll() {
        String sql = "SELECT COUNT(*) FROM sessions";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            LOGGER.error("Failed to count sessions", e);
            return 0L;
        }
    }

    public Map<SessionStatus, Long> countByStatus(LocalDate from, LocalDate to) {
        String sql = """
                SELECT status, COUNT(*) AS cnt
                FROM sessions
                WHERE (?::date IS NULL OR DATE(start_time) >= ?::date)
                  AND (?::date IS NULL OR DATE(start_time) <= ?::date)
                GROUP BY status
                """;
        java.sql.Date fromDate = from != null ? java.sql.Date.valueOf(from) : null;
        java.sql.Date toDate = to != null ? java.sql.Date.valueOf(to) : null;
        Map<SessionStatus, Long> result = new java.util.EnumMap<>(SessionStatus.class);
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDate(1, fromDate);
            ps.setDate(2, fromDate);
            ps.setDate(3, toDate);
            ps.setDate(4, toDate);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String statusStr = rs.getString("status");
                    long cnt = rs.getLong("cnt");
                    if (statusStr != null) {
                        try {
                            result.put(SessionStatus.valueOf(statusStr.toUpperCase()), cnt);
                        } catch (IllegalArgumentException ignored) {
                        }
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count sessions by status from={} to={}", from, to, e);
        }
        return result;
    }

    public Session createSession(Session session) {
        String sql = """
                INSERT INTO sessions (event_id, title, description, start_time, end_time, venue, capacity, status, base_price, materials_note)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?::session_status, ?, ?)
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
            throw SqlExceptionMapper.map(e, "Could not create session");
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
                    base_price = ?,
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
            throw SqlExceptionMapper.map(e, "Could not update session");
        }
    }

    public void deleteSession(long sessionId) {
        String sql = "UPDATE sessions SET status = 'CANCELLED'::session_status, updated_at = NOW() WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to cancel session {}", sessionId, e);
            throw SqlExceptionMapper.map(e, "Could not cancel session");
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

    public List<Session> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        String sql = "SELECT * FROM sessions WHERE id = ANY (?)";
        List<Session> results = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            java.sql.Array arr = connection.createArrayOf("bigint", ids.toArray());
            ps.setArray(1, arr);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapSession(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find sessions by ids {}", ids, e);
            return List.of();
        }
        return results;
    }

    public List<Session> findAll() {
        String sql = "SELECT * FROM sessions WHERE status != 'CANCELLED'::session_status ORDER BY start_time ASC";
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

    public Map<Long, String> findPresenterNamesBySessionIds(List<Long> sessionIds) {
        if (sessionIds == null || sessionIds.isEmpty()) {
            return Map.of();
        }
        String sql = """
                SELECT sp.session_id,
                       COALESCE(string_agg(p.full_name, ', ' ORDER BY p.full_name), '') AS presenter_names
                FROM session_presenters sp
                JOIN persons p ON p.id = sp.presenter_id
                WHERE sp.session_id = ANY (?)
                GROUP BY sp.session_id
                ORDER BY sp.session_id
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setArray(1, connection.createArrayOf("bigint", sessionIds.toArray()));
            try (ResultSet rs = ps.executeQuery()) {
                LinkedHashMap<Long, String> map = new LinkedHashMap<>();
                while (rs.next()) {
                    map.put(rs.getLong("session_id"), rs.getString("presenter_names"));
                }
                return map;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to load presenter names for sessions {}", sessionIds, e);
            return Map.of();
        }
    }

    public List<Session> findByEventId(long eventId) {
        String sql = "SELECT * FROM sessions WHERE event_id = ? AND status != 'CANCELLED'::session_status ORDER BY start_time ASC";
        return querySessions(sql, ps -> ps.setLong(1, eventId));
    }

    public void deleteByIds(List<Long> sessionIds) {
        if (sessionIds == null || sessionIds.isEmpty()) {
            return;
        }
        String sql = "UPDATE sessions SET status = 'CANCELLED'::session_status, updated_at = NOW() WHERE id = ANY (?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setArray(1, connection.createArrayOf("bigint", sessionIds.toArray()));
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to cancel sessions by ids {}", sessionIds, e);
            throw new RuntimeException("Could not cancel sessions", e);
        }
    }

    public void cancelSessionsByEventId(long eventId) {
        String sql = "UPDATE sessions SET status = 'CANCELLED'::session_status, updated_at = NOW() WHERE event_id = ? AND status != 'CANCELLED'::session_status";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to cancel sessions for event {}", eventId, e);
            throw new RuntimeException("Could not cancel sessions for event", e);
        }
    }

    public List<Session> findByAttendee(long attendeeId) {
        String sql = """
                SELECT s.*
                FROM schedules sch
                JOIN sessions s ON s.id = sch.session_id
                WHERE sch.attendee_id = ?
                  AND s.status != 'CANCELLED'::session_status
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
                  AND s.status != 'CANCELLED'::session_status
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

    public void updateSessionDetails(long sessionId, String title, String description, SessionStatus status) {
        String sql = """
                UPDATE sessions
                   SET title = ?,
                       description = ?,
                       status = ?::session_status,
                       updated_at = NOW()
                 WHERE id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, description);
            SessionStatus st = status != null ? status : SessionStatus.SCHEDULED;
            ps.setString(3, st.name());
            ps.setLong(4, sessionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to update details for session {}", sessionId, e);
            throw new RuntimeException("Could not update session details", e);
        }
    }

    public void updateSessionBasePrice(long sessionId, java.math.BigDecimal basePrice) {
        String sql = """
                UPDATE sessions
                   SET base_price = ?,
                       updated_at = NOW()
                 WHERE id = ?
                """;
        java.math.BigDecimal bp = basePrice != null ? basePrice : java.math.BigDecimal.ZERO;
        if (bp.compareTo(java.math.BigDecimal.ZERO) < 0) {
            bp = java.math.BigDecimal.ZERO;
        }
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setBigDecimal(1, bp);
            ps.setLong(2, sessionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to update base price for session {}", sessionId, e);
            throw new RuntimeException("Could not update session base price", e);
        }
    }

    public List<Session> findByEventIdFiltered(long eventId, String searchText, SessionStatus status) {
        String sql = """
                SELECT *
                FROM sessions
                WHERE event_id = ?
                  AND (?::text IS NULL OR ?::text = '' OR LOWER(title) LIKE LOWER(?::text) OR LOWER(COALESCE(venue,'')) LIKE LOWER(?::text))
                  AND ((? IS NULL AND status != 'CANCELLED'::session_status) OR (? IS NOT NULL AND status = ?::session_status))
                ORDER BY start_time ASC, id ASC
                """;
        String s = searchText != null ? searchText.trim() : null;
        String pattern = (s != null && !s.isBlank()) ? "%" + s + "%" : null;
        return querySessions(sql, ps -> {
            ps.setLong(1, eventId);
            ps.setString(2, s);
            ps.setString(3, s);
            ps.setString(4, pattern);
            ps.setString(5, pattern);
            ps.setString(6, status != null ? status.name() : null);
            ps.setString(7, status != null ? status.name() : null);
            ps.setString(8, status != null ? status.name() : null);
        });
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
        ps.setString(8, session.getStatus() != null ? session.getStatus().name() : SessionStatus.SCHEDULED.name());
        ps.setObject(9, session.getBasePrice() != null ? session.getBasePrice() : java.math.BigDecimal.ZERO);
        ps.setString(10, session.getMaterialsNote());
        if (includeId) {
            ps.setLong(11, session.getId());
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
        java.math.BigDecimal basePrice = rs.getBigDecimal("base_price");
        String materialsNote = rs.getString("materials_note");
        LocalDateTime createdAt = rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null;
        LocalDateTime updatedAt = rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null;
        return new Session(id, eventId, title, description, start, end, venue, capacity, status, basePrice, materialsNote, createdAt, updatedAt);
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

