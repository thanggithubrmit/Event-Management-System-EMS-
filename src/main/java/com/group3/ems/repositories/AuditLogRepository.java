package com.group3.ems.repositories;

/**
 * @author group3
 */

import com.group3.ems.models.AuditLog;
import org.postgresql.util.PGobject;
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

public class AuditLogRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuditLogRepository.class);
    private final Connection connection;

    public AuditLogRepository(Connection connection) {
        this.connection = connection;
    }

    public void log(AuditLog log) {
        save(log);
    }

    public Optional<AuditLog> findById(long id) {
        String sql = "SELECT * FROM audit_logs WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapAuditLog(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find audit log {}", id, e);
        }
        return Optional.empty();
    }

    public List<AuditLog> findAll() {
        String sql = "SELECT * FROM audit_logs ORDER BY created_at DESC, id DESC";
        return queryLogs(sql, ps -> {});
    }

    public List<AuditLog> findByActor(long personId) {
        String sql = "SELECT * FROM audit_logs WHERE actor_person_id = ? ORDER BY created_at DESC, id DESC";
        return queryLogs(sql, ps -> ps.setLong(1, personId));
    }

    public List<AuditLog> findByDateRange(LocalDateTime from, LocalDateTime to) {
        String sql = """
                SELECT * FROM audit_logs
                WHERE (?::timestamptz IS NULL OR created_at >= ?::timestamptz)
                  AND (?::timestamptz IS NULL OR created_at <= ?::timestamptz)
                ORDER BY created_at DESC, id DESC
                """;
        return queryLogs(sql, ps -> {
            ps.setObject(1, from);
            ps.setObject(2, from);
            ps.setObject(3, to);
            ps.setObject(4, to);
        });
    }

    public List<AuditLog> findLatest(int limit) {
        String sql = "SELECT * FROM audit_logs ORDER BY created_at DESC, id DESC LIMIT ?";
        return queryLogs(sql, ps -> ps.setInt(1, limit));
    }

    public AuditLog save(AuditLog auditLog) {
        String sql = """
                INSERT INTO audit_logs (actor_person_id, action_type, entity_type, entity_id, details)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setObject(1, auditLog.getActorPersonId());
            ps.setString(2, auditLog.getActionType());
            ps.setString(3, auditLog.getEntityType());
            ps.setObject(4, auditLog.getEntityId());
            if (auditLog.getDetails() != null) {
                PGobject json = new PGobject();
                json.setType("jsonb");
                json.setValue(auditLog.getDetails());
                ps.setObject(5, json);
            } else {
                ps.setObject(5, null);
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    auditLog.setId(keys.getLong(1));
                }
            }
            return auditLog;
        } catch (SQLException e) {
            LOGGER.error("Failed to insert audit log", e);
            throw new RuntimeException("Could not insert audit log", e);
        }
    }

    public void delete(long id) {
        String sql = "DELETE FROM audit_logs WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to delete audit log {}", id, e);
            throw new RuntimeException("Could not delete audit log", e);
        }
    }

    private List<AuditLog> queryLogs(String sql, ThrowingPreparedStatementConsumer binder) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.accept(ps);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<AuditLog> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    results.add(mapAuditLog(rs));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to query audit logs", e);
            return List.of();
        }
    }

    private AuditLog mapAuditLog(ResultSet rs) throws SQLException {
        AuditLog log = new AuditLog();
        log.setId(rs.getLong("id"));
        log.setActorPersonId(rs.getLong("actor_person_id"));
        log.setActionType(rs.getString("action_type"));
        log.setEntityType(rs.getString("entity_type"));
        log.setEntityId(rs.getLong("entity_id"));
        Object details = rs.getObject("details");
        log.setDetails(details != null ? details.toString() : null);
        log.setCreatedAt(rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null);
        return log;
    }

    @FunctionalInterface
    private interface ThrowingPreparedStatementConsumer {
        void accept(PreparedStatement ps) throws SQLException;
    }
}

