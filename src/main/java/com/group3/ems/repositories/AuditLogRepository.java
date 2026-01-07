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
import java.util.Objects;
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

    public record CountByStringRow(String key, long count) {
    }

    public record TopActorRow(Long actorPersonId, long count) {
    }

    public List<CountByStringRow> countByActionType(LocalDateTime from, LocalDateTime to, int limit) {
        String sql = """
                SELECT action_type AS key, COUNT(*) AS cnt
                FROM audit_logs
                WHERE (?::timestamptz IS NULL OR created_at >= ?::timestamptz)
                  AND (?::timestamptz IS NULL OR created_at <= ?::timestamptz)
                GROUP BY action_type
                ORDER BY cnt DESC, action_type ASC
                LIMIT ?
                """;
        int lim = limit > 0 ? limit : 50;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setObject(1, from);
            ps.setObject(2, from);
            ps.setObject(3, to);
            ps.setObject(4, to);
            ps.setInt(5, lim);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<CountByStringRow> out = new java.util.ArrayList<>();
                while (rs.next()) {
                    out.add(new CountByStringRow(rs.getString("key"), rs.getLong("cnt")));
                }
                return out;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count audit logs by action type from={} to={}", from, to, e);
            return List.of();
        }
    }

    public List<CountByStringRow> countByEntityType(LocalDateTime from, LocalDateTime to, int limit) {
        String sql = """
                SELECT entity_type AS key, COUNT(*) AS cnt
                FROM audit_logs
                WHERE (?::timestamptz IS NULL OR created_at >= ?::timestamptz)
                  AND (?::timestamptz IS NULL OR created_at <= ?::timestamptz)
                GROUP BY entity_type
                ORDER BY cnt DESC, entity_type ASC
                LIMIT ?
                """;
        int lim = limit > 0 ? limit : 50;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setObject(1, from);
            ps.setObject(2, from);
            ps.setObject(3, to);
            ps.setObject(4, to);
            ps.setInt(5, lim);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<CountByStringRow> out = new java.util.ArrayList<>();
                while (rs.next()) {
                    out.add(new CountByStringRow(rs.getString("key"), rs.getLong("cnt")));
                }
                return out;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count audit logs by entity type from={} to={}", from, to, e);
            return List.of();
        }
    }

    public List<TopActorRow> findTopActors(LocalDateTime from, LocalDateTime to, int limit) {
        String sql = """
                SELECT actor_person_id AS actor_id, COUNT(*) AS cnt
                FROM audit_logs
                WHERE actor_person_id IS NOT NULL
                  AND (?::timestamptz IS NULL OR created_at >= ?::timestamptz)
                  AND (?::timestamptz IS NULL OR created_at <= ?::timestamptz)
                GROUP BY actor_person_id
                ORDER BY cnt DESC, actor_person_id ASC
                LIMIT ?
                """;
        int lim = limit > 0 ? limit : 10;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setObject(1, from);
            ps.setObject(2, from);
            ps.setObject(3, to);
            ps.setObject(4, to);
            ps.setInt(5, lim);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<TopActorRow> out = new java.util.ArrayList<>();
                while (rs.next()) {
                    out.add(new TopActorRow(rs.getObject("actor_id", Long.class), rs.getLong("cnt")));
                }
                return out;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find top audit actors from={} to={}", from, to, e);
            return List.of();
        }
    }

    public List<AuditLog> findLatest(int limit) {
        String sql = "SELECT * FROM audit_logs ORDER BY created_at DESC, id DESC LIMIT ?";
        return queryLogs(sql, ps -> ps.setInt(1, limit));
    }

    public List<AuditLog> findLatest(int limit, int offset) {
        String sql = "SELECT * FROM audit_logs ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?";
        return queryLogs(sql, ps -> {
            ps.setInt(1, limit);
            ps.setInt(2, offset);
        });
    }

    public record AuditLogFilter(
            Long actorPersonId,
            String entityType,
            String actionType,
            Long entityId,
            LocalDateTime dateFrom,
            LocalDateTime dateTo
    ) {
    }

    public List<AuditLog> findByFilters(AuditLogFilter filter, int limit, int offset) {
        AuditLogFilter f = filter != null ? filter : new AuditLogFilter(null, null, null, null, null, null);
        String sql = """
                SELECT *
                FROM audit_logs
                WHERE (?::bigint IS NULL OR actor_person_id = ?::bigint)
                  AND (?::text IS NULL OR ?::text = '' OR entity_type = ?::text)
                  AND (?::text IS NULL OR ?::text = '' OR action_type = ?::text)
                  AND (?::bigint IS NULL OR entity_id = ?::bigint)
                  AND (?::timestamptz IS NULL OR created_at >= ?::timestamptz)
                  AND (?::timestamptz IS NULL OR created_at <= ?::timestamptz)
                ORDER BY created_at DESC, id DESC
                LIMIT ? OFFSET ?
                """;
        return queryLogs(sql, ps -> {
            ps.setObject(1, f.actorPersonId());
            ps.setObject(2, f.actorPersonId());
            ps.setString(3, f.entityType());
            ps.setString(4, f.entityType());
            ps.setString(5, f.entityType());
            ps.setString(6, f.actionType());
            ps.setString(7, f.actionType());
            ps.setString(8, f.actionType());
            ps.setObject(9, f.entityId());
            ps.setObject(10, f.entityId());
            ps.setObject(11, f.dateFrom());
            ps.setObject(12, f.dateFrom());
            ps.setObject(13, f.dateTo());
            ps.setObject(14, f.dateTo());
            ps.setInt(15, limit);
            ps.setInt(16, offset);
        });
    }

    public AuditLog save(AuditLog auditLog) {
        Objects.requireNonNull(auditLog, "auditLog");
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
        log.setActorPersonId(rs.getObject("actor_person_id", Long.class));
        log.setActionType(rs.getString("action_type"));
        log.setEntityType(rs.getString("entity_type"));
        log.setEntityId(rs.getObject("entity_id", Long.class));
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

