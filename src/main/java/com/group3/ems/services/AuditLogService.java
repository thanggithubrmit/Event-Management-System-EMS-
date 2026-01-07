package com.group3.ems.services;

/**
 * Centralized audit logging service.
 *
 * Requirements:
 * - Called ONLY by services (never by JavaFX controllers)
 * - Called AFTER successful state mutations
 * - Must not break primary workflows if audit logging fails
 *
 * @author group3
 */

import com.group3.ems.models.AuditLog;
import com.group3.ems.repositories.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class AuditLogService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuditLogService.class);

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = Objects.requireNonNull(auditLogRepository);
    }

    public void logAction(Long actorPersonId,
                          String actionType,
                          String entityType,
                          Long entityId,
                          Map<String, Object> detailsMap) {
        try {
            AuditLog log = new AuditLog();
            log.setActorPersonId(actorPersonId);
            log.setActionType(actionType);
            log.setEntityType(entityType);
            log.setEntityId(entityId);
            log.setDetails(detailsMap != null ? toJson(detailsMap) : null);
            log.setCreatedAt(LocalDateTime.now());
            auditLogRepository.save(log);
        } catch (Exception e) {
            // Must not break primary workflows
            LOGGER.warn("Audit logging failed for actionType={} entityType={} entityId={}",
                    actionType, entityType, entityId, e);
        }
    }

    public List<AuditLog> findLatest(int limit, int offset) {
        return auditLogRepository.findLatest(limit, offset);
    }

    public List<AuditLog> findByFilters(AuditLogRepository.AuditLogFilter filter, int limit, int offset) {
        return auditLogRepository.findByFilters(filter, limit, offset);
    }

    public List<AuditLogRepository.CountByStringRow> countByActionType(LocalDateTime from, LocalDateTime to, int limit) {
        return auditLogRepository.countByActionType(from, to, limit);
    }

    public List<AuditLogRepository.CountByStringRow> countByEntityType(LocalDateTime from, LocalDateTime to, int limit) {
        return auditLogRepository.countByEntityType(from, to, limit);
    }

    public List<AuditLogRepository.TopActorRow> findTopActors(LocalDateTime from, LocalDateTime to, int limit) {
        return auditLogRepository.findTopActors(from, to, limit);
    }

    /**
     * Minimal JSON serializer for audit JSONB (no extra dependencies).
     * Supports: Map, List/Collection, String, Number, Boolean, null.
     */
    public String toJson(Object value) {
        StringBuilder sb = new StringBuilder();
        writeJson(sb, value);
        return sb.toString();
    }

    public String prettyPrintJson(String rawJson) {
        if (rawJson == null) return "";
        return JsonPrettyPrinter.pretty(rawJson);
    }

    private void writeJson(StringBuilder sb, Object value) {
        if (value == null) {
            sb.append("null");
            return;
        }
        if (value instanceof String s) {
            sb.append("\"").append(escape(s)).append("\"");
            return;
        }
        if (value instanceof Number || value instanceof Boolean) {
            sb.append(String.valueOf(value));
            return;
        }
        if (value instanceof Map<?, ?> map) {
            sb.append("{");
            boolean first = true;
            for (Map.Entry<?, ?> e : map.entrySet()) {
                if (!first) sb.append(",");
                first = false;
                String k = String.valueOf(e.getKey());
                sb.append("\"").append(escape(k)).append("\":");
                writeJson(sb, e.getValue());
            }
            sb.append("}");
            return;
        }
        if (value instanceof Collection<?> col) {
            sb.append("[");
            boolean first = true;
            for (Object o : col) {
                if (!first) sb.append(",");
                first = false;
                writeJson(sb, o);
            }
            sb.append("]");
            return;
        }

        // Fallback: toString as JSON string
        sb.append("\"").append(escape(String.valueOf(value))).append("\"");
    }

    private String escape(String s) {
        StringBuilder out = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\' -> out.append("\\\\");
                case '"' -> out.append("\\\"");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.toString();
    }

    /**
     * Lightweight JSON pretty printer for displaying details.
     */
    private static final class JsonPrettyPrinter {
        private JsonPrettyPrinter() {
        }

        static String pretty(String json) {
            String trimmed = json.trim();
            if (trimmed.isEmpty()) return "";

            StringBuilder out = new StringBuilder(trimmed.length() + 64);
            int indent = 0;
            boolean inString = false;
            boolean escaped = false;

            for (int i = 0; i < trimmed.length(); i++) {
                char c = trimmed.charAt(i);

                if (inString) {
                    out.append(c);
                    if (escaped) {
                        escaped = false;
                    } else if (c == '\\') {
                        escaped = true;
                    } else if (c == '"') {
                        inString = false;
                    }
                    continue;
                }

                switch (c) {
                    case '"' -> {
                        inString = true;
                        out.append(c);
                    }
                    case '{', '[' -> {
                        out.append(c).append('\n');
                        indent++;
                        out.append("  ".repeat(Math.max(0, indent)));
                    }
                    case '}', ']' -> {
                        out.append('\n');
                        indent = Math.max(0, indent - 1);
                        out.append("  ".repeat(Math.max(0, indent)));
                        out.append(c);
                    }
                    case ',' -> {
                        out.append(c).append('\n');
                        out.append("  ".repeat(Math.max(0, indent)));
                    }
                    case ':' -> out.append(": ");
                    default -> {
                        if (!Character.isWhitespace(c)) {
                            out.append(c);
                        }
                    }
                }
            }
            return out.toString();
        }
    }

    // Convenience helpers for details maps (optional)
    public Map<String, Object> mapOf(String k1, Object v1) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put(k1, v1);
        return m;
    }
}


