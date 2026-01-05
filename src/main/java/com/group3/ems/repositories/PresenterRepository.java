package com.group3.ems.repositories;

/**
 * @author group3
 */

import com.group3.ems.models.Presenter;
import com.group3.ems.models.enums.PresenterRole;
import com.group3.ems.models.enums.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.Map;

public class PresenterRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(PresenterRepository.class);
    private final Connection connection;

    public PresenterRepository(Connection connection) {
        this.connection = connection;
    }

    public Optional<Presenter> findById(long id) {
        String sql = """
                SELECT p.id,
                       p.full_name,
                       p.date_of_birth,
                       pr.bio,
                       pr.role AS presenter_role
                FROM presenters pr
                JOIN persons p ON p.id = pr.person_id
                WHERE p.id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapPresenter(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find presenter {}", id, e);
        }
        return Optional.empty();
    }

    public List<Presenter> findAll() {
        String sql = """
                SELECT p.id,
                       p.full_name,
                       p.date_of_birth,
                       pr.bio,
                       pr.role AS presenter_role
                FROM presenters pr
                JOIN persons p ON p.id = pr.person_id
                """;
        return queryPresenters(sql, ps -> {
        });
    }

    public List<Presenter> findByEventId(long eventId) {
        String sql = """
                SELECT p.id,
                       p.full_name,
                       p.date_of_birth,
                       pr.bio,
                       pr.role AS presenter_role
                FROM presenters pr
                JOIN persons p ON p.id = pr.person_id
                JOIN session_presenters sp ON sp.presenter_id = pr.person_id
                JOIN sessions s ON s.id = sp.session_id
                WHERE s.event_id = ?
                """;
        return queryPresenters(sql, ps -> ps.setLong(1, eventId));
    }

    public Optional<Presenter> findByPersonId(long personId) {
        return findById(personId);
    }

    public List<Presenter> findFeaturedPresenters(int limit) {
        int lim = limit <= 0 ? 6 : limit;
        String sql = """
                SELECT p.id,
                       p.full_name,
                       p.date_of_birth,
                       pr.bio,
                       pr.role AS presenter_role
                FROM presenters pr
                JOIN persons p ON p.id = pr.person_id
                ORDER BY p.updated_at DESC, p.id DESC
                LIMIT ?
                """;
        return queryPresenters(sql, ps -> ps.setInt(1, lim));
    }

    public List<com.group3.ems.models.Session> findSessionsByPresenter(long presenterId) {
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
                ArrayList<com.group3.ems.models.Session> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapSession(rs));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to load sessions for presenter {}", presenterId, e);
            return List.of();
        }
    }

    public void updatePresenterProfile(long presenterId, String bio, PresenterRole presenterRole) {
        String sql = """
                UPDATE presenters
                   SET bio = ?,
                       role = ?::presenter_role
                 WHERE person_id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, bio);
            ps.setString(2, presenterRole != null ? presenterRole.name() : PresenterRole.OTHER.name());
            ps.setLong(3, presenterId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to update presenter profile {}", presenterId, e);
            throw new RuntimeException("Could not update presenter profile", e);
        }
    }

    public int getSessionCount(long presenterId) {
        String sql = """
                SELECT COUNT(DISTINCT sp.session_id)
                FROM session_presenters sp
                WHERE sp.presenter_id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, presenterId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to get session count for presenter {}", presenterId, e);
            return 0;
        }
    }

    public double getAverageAudienceSize(long presenterId) {
        String sql = """
                SELECT COALESCE(AVG(audience_size), 0)
                FROM (
                    SELECT sp.session_id,
                           COUNT(t.id) FILTER (WHERE t.status IN ('ACTIVE','USED')) AS audience_size
                    FROM session_presenters sp
                    LEFT JOIN tickets t ON t.session_id = sp.session_id
                    WHERE sp.presenter_id = ?
                    GROUP BY sp.session_id
                ) x
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, presenterId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0.0;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to get average audience size for presenter {}", presenterId, e);
            return 0.0;
        }
    }

    public Map<String, Integer> getSessionAudienceStats(long presenterId) {
        String sql = """
                    SELECT s.title, COUNT(t.id) as cnt
                    FROM sessions s
                    JOIN session_presenters sp ON sp.session_id = s.id
                    LEFT JOIN tickets t ON t.session_id = s.id AND t.status IN ('ACTIVE', 'USED')
                    WHERE sp.presenter_id = ?
                      AND s.status != 'CANCELLED'::session_status
                    GROUP BY s.id, s.title
                """;
        Map<String, Integer> stats = new HashMap<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, presenterId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    stats.put(rs.getString("title"), rs.getInt("cnt"));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to get audience stats", e);
        }
        return stats;
    }

    public Map<com.group3.ems.models.enums.EventType, Long> getEventTypeDistribution(long presenterId) {
        String sql = """
                SELECT e.type, COUNT(DISTINCT e.id) AS event_count
                FROM session_presenters sp
                JOIN sessions s ON s.id = sp.session_id
                JOIN events e ON e.id = s.event_id
                WHERE sp.presenter_id = ?
                GROUP BY e.type
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, presenterId);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.EnumMap<com.group3.ems.models.enums.EventType, Long> map = new java.util.EnumMap<>(
                        com.group3.ems.models.enums.EventType.class);
                while (rs.next()) {
                    String typeStr = rs.getString("type");
                    long cnt = rs.getLong("event_count");
                    if (typeStr != null) {
                        map.put(com.group3.ems.models.enums.EventType.valueOf(typeStr.toUpperCase()), cnt);
                    }
                }
                return map;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to get event type distribution for presenter {}", presenterId, e);
            return Map.of();
        }
    }

    public Map<LocalDate, Integer> getEngagementTrends(long presenterId) {
        String sql = """
                SELECT s.start_time::date AS session_date,
                       COUNT(t.id) FILTER (WHERE t.status IN ('ACTIVE','USED')) AS audience_size
                FROM session_presenters sp
                JOIN sessions s ON s.id = sp.session_id
                LEFT JOIN tickets t ON t.session_id = s.id
                WHERE sp.presenter_id = ?
                GROUP BY s.start_time::date
                ORDER BY s.start_time::date
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, presenterId);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.LinkedHashMap<LocalDate, Integer> map = new java.util.LinkedHashMap<>();
                while (rs.next()) {
                    LocalDate d = rs.getObject("session_date", LocalDate.class);
                    int size = rs.getInt("audience_size");
                    if (d != null) {
                        map.put(d, size);
                    }
                }
                return map;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to get engagement trends for presenter {}", presenterId, e);
            return Map.of();
        }
    }

    public Presenter save(Presenter presenter) {
        throw new UnsupportedOperationException("Saving presenters is not supported in visitor mode");
    }

    public void delete(long id) {
        throw new UnsupportedOperationException("Deleting presenters is not supported in visitor mode");
    }

    private List<Presenter> queryPresenters(String sql, ThrowingPreparedStatementConsumer binder) {
        List<Presenter> results = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.accept(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapPresenter(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to query presenters", e);
        }
        return results;
    }

    private Presenter mapPresenter(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        String fullName = rs.getString("full_name");
        LocalDate dob = rs.getDate("date_of_birth") != null ? rs.getDate("date_of_birth").toLocalDate() : null;
        String bio = rs.getString("bio");
        String presenterRoleStr = rs.getString("presenter_role");
        PresenterRole presenterRole = presenterRoleStr != null
                ? PresenterRole.valueOf(presenterRoleStr.toUpperCase())
                : PresenterRole.OTHER;
        // Restricted info: do not expose phone/email/username/password
        return new Presenter(id, fullName, dob, null, null,
                null, null, Role.PRESENTER, null, null, bio, presenterRole);
    }

    private com.group3.ems.models.Session mapSession(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        long eventId = rs.getLong("event_id");
        String title = rs.getString("title");
        String description = rs.getString("description");
        LocalDateTime start = rs.getTimestamp("start_time") != null ? rs.getTimestamp("start_time").toLocalDateTime()
                : null;
        LocalDateTime end = rs.getTimestamp("end_time") != null ? rs.getTimestamp("end_time").toLocalDateTime() : null;
        String venue = rs.getString("venue");
        int capacity = rs.getInt("capacity");
        String statusStr = rs.getString("status");
        com.group3.ems.models.enums.SessionStatus status = statusStr != null
                ? com.group3.ems.models.enums.SessionStatus.valueOf(statusStr.toUpperCase())
                : null;
        java.math.BigDecimal basePrice = rs.getBigDecimal("base_price");
        String materialsNote = rs.getString("materials_note");
        LocalDateTime createdAt = rs.getTimestamp("created_at") != null
                ? rs.getTimestamp("created_at").toLocalDateTime()
                : null;
        LocalDateTime updatedAt = rs.getTimestamp("updated_at") != null
                ? rs.getTimestamp("updated_at").toLocalDateTime()
                : null;
        return new com.group3.ems.models.Session(id, eventId, title, description, start, end, venue, capacity, status,
                basePrice, materialsNote, createdAt, updatedAt);
    }

    @FunctionalInterface
    private interface ThrowingPreparedStatementConsumer {
        void accept(PreparedStatement ps) throws SQLException;
    }
}
