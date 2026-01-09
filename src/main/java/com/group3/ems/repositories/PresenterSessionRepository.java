package com.group3.ems.repositories;

/**
 * @author group3
 */

import com.group3.ems.models.PresenterSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class PresenterSessionRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(PresenterSessionRepository.class);
    private final Connection connection;

    public PresenterSessionRepository(Connection connection) {
        this.connection = connection;
    }

    public void addPresenterToSession(long presenterId, long sessionId) {
        String sql = "INSERT INTO session_presenters (session_id, presenter_id) VALUES (?, ?) ON CONFLICT DO NOTHING";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            ps.setLong(2, presenterId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to add presenter {} to session {}", presenterId, sessionId, e);
            throw new RuntimeException("Could not assign presenter", e);
        }
    }

    public void removePresenterFromSession(long presenterId, long sessionId) {
        String sql = "DELETE FROM session_presenters WHERE session_id = ? AND presenter_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            ps.setLong(2, presenterId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to remove presenter {} from session {}", presenterId, sessionId, e);
            throw new RuntimeException("Could not remove presenter", e);
        }
    }

    public List<PresenterSession> findBySessionId(long sessionId) {
        String sql = "SELECT session_id, presenter_id FROM session_presenters WHERE session_id = ?";
        return query(sql, ps -> ps.setLong(1, sessionId));
    }

    public List<PresenterSession> findByPresenterId(long presenterId) {
        String sql = "SELECT session_id, presenter_id FROM session_presenters WHERE presenter_id = ?";
        return query(sql, ps -> ps.setLong(1, presenterId));
    }

    public List<Long> findPresenterIdsByEventId(long eventId) {
        String sql = """
                SELECT DISTINCT sp.presenter_id
                FROM session_presenters sp
                JOIN sessions s ON s.id = sp.session_id
                WHERE s.event_id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<Long> ids = new java.util.ArrayList<>();
                while (rs.next()) {
                    ids.add(rs.getLong("presenter_id"));
                }
                return ids;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find presenter ids for event {}", eventId, e);
            return List.of();
        }
    }

    private List<PresenterSession> query(String sql, ThrowingPreparedStatementConsumer binder) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.accept(ps);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<PresenterSession> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    PresenterSession psess = new PresenterSession(
                            rs.getLong("presenter_id"),
                            rs.getLong("session_id")
                    );
                    results.add(psess);
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to query presenter sessions", e);
            return List.of();
        }
    }

    @FunctionalInterface
    private interface ThrowingPreparedStatementConsumer {
        void accept(PreparedStatement ps) throws SQLException;
    }
}

