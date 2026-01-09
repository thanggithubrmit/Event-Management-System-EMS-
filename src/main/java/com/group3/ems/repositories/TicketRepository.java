package com.group3.ems.repositories;

/**
 * @author group3
 */

import com.group3.ems.models.Ticket;
import com.group3.ems.models.TicketQrCode;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;
import com.group3.ems.models.filters.TicketFilter;
import com.group3.ems.utils.QRCodeGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class TicketRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(TicketRepository.class);
    private final Connection connection;

    public TicketRepository(Connection connection) {
        this.connection = connection;
    }

    public Ticket createTicket(Ticket ticket) {
        String insertTicket = """
                INSERT INTO tickets (ticket_type, price, status, attendee_id, session_id)
                VALUES (?::ticket_type, ?, ?::ticket_status, ?, ?)
                ON CONFLICT (attendee_id, session_id) 
                DO UPDATE SET
                    status = 'ACTIVE'::ticket_status,
                    ticket_type = EXCLUDED.ticket_type,
                    price = EXCLUDED.price,
                    cancelled_at = NULL
                RETURNING id
                """;
        String insertQr = """
                INSERT INTO ticket_qr_codes (ticket_id, qr_code_data, code_string, status, expires_at)
                VALUES (?, ?, ?, ?::ticket_status, ?)
                """;
        try {
            if (ticket.getPrice() == null) {
                // Repository must only persist the final price; pricing logic belongs to the service layer.
                throw new IllegalArgumentException("Ticket price must be provided (calculated in service layer).");
            }
            connection.setAutoCommit(false);
            TicketType type = ticket.getType() != null ? ticket.getType() : TicketType.STANDARD;
            TicketStatus status = ticket.getStatus() != null ? ticket.getStatus() : TicketStatus.ACTIVE;

            try (PreparedStatement ps = connection.prepareStatement(insertTicket, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, type.name());
                ps.setBigDecimal(2, ticket.getPrice());
                ps.setString(3, status.name());
                ps.setLong(4, ticket.getAttendeeId());
                ps.setLong(5, ticket.getSessionId());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        ticket.setId(keys.getLong(1));
                    }
                }
            }

            // Generate Real QR Data
            String codeString = "TICKET-" + UUID.randomUUID().toString(); 

            // GENERATE QR IMAGE USING LIBRARY
            byte[] qrBytes = QRCodeGenerator.generateQRCodeImage(codeString, 200, 200);
            if (qrBytes == null) {
                LOGGER.warn("QR Generation failed, using placeholder");
                qrBytes = "QR_ERROR".getBytes();
            }
            // Default expiry: 30 days
            LocalDateTime expiresAt = LocalDateTime.now().plusDays(30);

            try (PreparedStatement ps = connection.prepareStatement(insertQr)) {
                ps.setLong(1, ticket.getId());
                ps.setBytes(2, qrBytes);
                ps.setString(3, codeString);
                ps.setString(4, status.name());
                ps.setTimestamp(5, Timestamp.valueOf(expiresAt));
                ps.executeUpdate();
            }

            TicketQrCode qr = new TicketQrCode(0, ticket.getId(), qrBytes, codeString, status, expiresAt, null,
                    LocalDateTime.now());
            ticket.setQrCode(qr);

            connection.commit();
            return ticket;
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException ex) {
                LOGGER.warn("Failed to rollback ticket create", ex);
            }
            LOGGER.error("Failed to create ticket for attendee {} session {}", ticket.getAttendeeId(),
                    ticket.getSessionId(), e);
            throw new RuntimeException("Could not create ticket", e);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                LOGGER.warn("Failed to reset autocommit", e);
            }
        }
    }

    public void updateTicketStatus(long ticketId, TicketStatus status) {
        String updateTicket = """
                UPDATE tickets
                   SET status = ?::ticket_status,
                       cancelled_at = CASE WHEN ?::ticket_status = 'CANCELLED' THEN NOW() ELSE cancelled_at END
                 WHERE id = ?
                """;
        String updateQr = """
                UPDATE ticket_qr_codes
                   SET status = ?::ticket_status,
                       used_at = CASE WHEN ?::ticket_status = 'USED' THEN NOW() ELSE used_at END
                 WHERE ticket_id = ?
                """;
        try {
            connection.setAutoCommit(false);
            try (PreparedStatement ps = connection.prepareStatement(updateTicket)) {
                ps.setString(1, status.name());
                ps.setString(2, status.name());
                ps.setLong(3, ticketId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = connection.prepareStatement(updateQr)) {
                ps.setString(1, status.name());
                ps.setString(2, status.name());
                ps.setLong(3, ticketId);
                ps.executeUpdate();
            }
            connection.commit();
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException ex) {
                LOGGER.warn("Failed to rollback ticket status update", ex);
            }
            LOGGER.error("Failed to update ticket status {}", ticketId, e);
            throw new RuntimeException("Could not update ticket status", e);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                LOGGER.warn("Failed to reset autocommit", e);
            }
        }
    }

    public long countByStatus(TicketStatus status) {
        String sql = "SELECT COUNT(*) FROM tickets WHERE status = ?::ticket_status";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, status != null ? status.name() : TicketStatus.ACTIVE.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count tickets by status {}", status, e);
            return 0L;
        }
    }

    public long countByStatuses(List<TicketStatus> statuses) {
        if (statuses == null || statuses.isEmpty()) {
            return 0L;
        }
        String sql = "SELECT COUNT(*) FROM tickets WHERE status = ANY (?::ticket_status[])";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            String[] values = statuses.stream().map(Enum::name).toArray(String[]::new);
            ps.setArray(1, connection.createArrayOf("ticket_status", values));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count tickets by statuses {}", statuses, e);
            return 0L;
        }
    }

    public List<Ticket> findForAdmin(Long eventId, TicketStatus status, LocalDate dateFrom, LocalDate dateTo) {
        return findForAdmin(eventId, null, status, dateFrom, dateTo, null);
    }

    public List<Ticket> findForAdmin(Long eventId,
                                     Long sessionId,
                                     TicketStatus status,
                                     LocalDate dateFrom,
                                     LocalDate dateTo,
                                     String searchText) {
        String sql = """
                SELECT t.*,
                       q.qr_code_data AS qr_code_data,
                       q.used_at AS used_at,
                       q.id AS qr_id,
                       q.code_string AS qr_code_string,
                       q.status AS qr_status,
                       q.expires_at AS qr_expires_at,
                       q.created_at AS qr_created_at
                FROM tickets t
                JOIN sessions s ON s.id = t.session_id
                JOIN events e ON e.id = s.event_id
                JOIN persons p ON p.id = t.attendee_id
                LEFT JOIN LATERAL (
                    SELECT q1.*
                    FROM ticket_qr_codes q1
                    WHERE q1.ticket_id = t.id
                    ORDER BY q1.created_at DESC
                    LIMIT 1
                ) q ON TRUE
                WHERE (?::bigint IS NULL OR e.id = ?::bigint)
                  AND (?::bigint IS NULL OR s.id = ?::bigint)
                  AND (?::text IS NULL OR t.status = ?::ticket_status)
                  AND (?::date IS NULL OR q.created_at::date >= ?::date)
                  AND (?::date IS NULL OR q.created_at::date <= ?::date)
                  AND (
                        ?::text IS NULL
                        OR ?::text = ''
                        OR LOWER(e.name) LIKE LOWER(?::text)
                        OR LOWER(s.title) LIKE LOWER(?::text)
                        OR LOWER(p.full_name) LIKE LOWER(?::text)
                        OR LOWER(p.username) LIKE LOWER(?::text)
                        OR LOWER(p.email) LIKE LOWER(?::text)
                        OR LOWER(COALESCE(q.code_string,'')) LIKE LOWER(?::text)
                  )
                ORDER BY q.created_at DESC NULLS LAST, t.id DESC
                """;
        String sText = searchText != null ? searchText.trim() : null;
        String pattern = (sText != null && !sText.isBlank()) ? "%" + sText + "%" : null;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setObject(1, eventId);
            ps.setObject(2, eventId);
            ps.setObject(3, sessionId);
            ps.setObject(4, sessionId);
            ps.setString(5, status != null ? status.name() : null);
            ps.setString(6, status != null ? status.name() : null);
            java.sql.Date from = dateFrom != null ? java.sql.Date.valueOf(dateFrom) : null;
            java.sql.Date to = dateTo != null ? java.sql.Date.valueOf(dateTo) : null;
            ps.setDate(7, from);
            ps.setDate(8, from);
            ps.setDate(9, to);
            ps.setDate(10, to);
            ps.setString(11, sText);
            ps.setString(12, sText);
            ps.setString(13, pattern);
            ps.setString(14, pattern);
            ps.setString(15, pattern);
            ps.setString(16, pattern);
            ps.setString(17, pattern);
            ps.setString(18, pattern);
            return queryTickets(ps);
        } catch (SQLException e) {
            LOGGER.error("Failed to query tickets for admin", e);
            return List.of();
        }
    }

    public int bulkGenerateTicketsForSession(long sessionId, TicketType type, BigDecimal price) {
        String insertTickets = """
                INSERT INTO tickets (ticket_type, price, status, attendee_id, session_id)
                SELECT ?::ticket_type,
                       ?,
                       'ACTIVE'::ticket_status,
                       sch.attendee_id,
                       sch.session_id
                FROM schedules sch
                WHERE sch.session_id = ?
                ON CONFLICT (attendee_id, session_id) DO NOTHING
                """;
        String selectMissingQr = """
                SELECT t.id
                FROM tickets t
                WHERE t.session_id = ?
                  AND NOT EXISTS (SELECT 1 FROM ticket_qr_codes q WHERE q.ticket_id = t.id)
                ORDER BY t.id ASC
                """;
        String insertQr = """
                INSERT INTO ticket_qr_codes (ticket_id, qr_code_data, code_string, status, expires_at)
                VALUES (?, ?, ?, 'ACTIVE'::ticket_status, ?)
                """;
        try {
            connection.setAutoCommit(false);
            int inserted;
            try (PreparedStatement ps = connection.prepareStatement(insertTickets)) {
                ps.setString(1, (type != null ? type : TicketType.STANDARD).name());
                ps.setBigDecimal(2, price != null ? price : BigDecimal.ZERO);
                ps.setLong(3, sessionId);
                inserted = ps.executeUpdate();
            }

            try (PreparedStatement psSel = connection.prepareStatement(selectMissingQr)) {
                psSel.setLong(1, sessionId);
                try (ResultSet rs = psSel.executeQuery()) {
                    while (rs.next()) {
                        long ticketId = rs.getLong("id");
                        try (PreparedStatement psIns = connection.prepareStatement(insertQr)) {
                            psIns.setLong(1, ticketId);
                            psIns.setBytes(2, "QR_PLACEHOLDER".getBytes());
                            psIns.setString(3, UUID.randomUUID().toString());
                            psIns.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now().plusDays(30)));
                            psIns.executeUpdate();
                        }
                    }
                }
            }

            connection.commit();
            return inserted;
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException ex) {
                LOGGER.warn("Failed to rollback bulk ticket generation for session", ex);
            }
            LOGGER.error("Failed to bulk generate tickets for session {}", sessionId, e);
            throw new RuntimeException("Could not generate tickets", e);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                LOGGER.warn("Failed to reset autocommit", e);
            }
        }
    }

    public Map<Long, Integer> countRegisteredBySessionIds(List<Long> sessionIds) {
        if (sessionIds == null || sessionIds.isEmpty()) {
            return Map.of();
        }
        String sql = """
                SELECT t.session_id, COUNT(*) AS cnt
                FROM tickets t
                WHERE t.session_id = ANY (?)
                  AND t.status IN ('ACTIVE','USED')
                GROUP BY t.session_id
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setArray(1, connection.createArrayOf("bigint", sessionIds.toArray()));
            try (ResultSet rs = ps.executeQuery()) {
                java.util.HashMap<Long, Integer> map = new java.util.HashMap<>();
                while (rs.next()) {
                    map.put(rs.getLong("session_id"), rs.getInt("cnt"));
                }
                return map;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count registered by session ids {}", sessionIds, e);
            return Map.of();
        }
    }

    public List<Long> findAttendeeIdsRegisteredForSession(long sessionId) {
        String sql = """
                SELECT DISTINCT t.attendee_id
                FROM tickets t
                WHERE t.session_id = ?
                  AND t.status IN ('ACTIVE','USED')
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<Long> ids = new java.util.ArrayList<>();
                while (rs.next()) {
                    ids.add(rs.getLong("attendee_id"));
                }
                return ids;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find attendee ids registered for session {}", sessionId, e);
            return List.of();
        }
    }

    public List<Long> findAttendeeIdsRegisteredForEvent(long eventId) {
        String sql = """
                SELECT DISTINCT t.attendee_id
                FROM tickets t
                JOIN sessions s ON s.id = t.session_id
                WHERE s.event_id = ?
                  AND t.status IN ('ACTIVE','USED')
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<Long> ids = new java.util.ArrayList<>();
                while (rs.next()) {
                    ids.add(rs.getLong("attendee_id"));
                }
                return ids;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find attendee ids registered for event {}", eventId, e);
            return List.of();
        }
    }

    public record RegistrationTrendRow(LocalDate periodDate, long registrationsCount, long uniqueAttendeesCount, long eventsCount) {
    }

    public record CountByStatusRow(TicketStatus status, long count) {
    }

    public record CountByTypeRow(TicketType type, long count) {
    }

    public record RegistrationsPerDayRow(LocalDate day, long registrations) {
    }

    public List<CountByStatusRow> countByStatus(LocalDate from, LocalDate to, Long eventId) {
        String sql = """
                SELECT t.status AS status, COUNT(*) AS cnt
                FROM tickets t
                JOIN ticket_qr_codes q ON q.ticket_id = t.id
                JOIN sessions s ON s.id = t.session_id
                WHERE (?::bigint IS NULL OR s.event_id = ?::bigint)
                  AND (?::date IS NULL OR DATE(q.created_at) >= ?::date)
                  AND (?::date IS NULL OR DATE(q.created_at) <= ?::date)
                GROUP BY t.status
                ORDER BY cnt DESC
                """;
        java.sql.Date fromDate = from != null ? java.sql.Date.valueOf(from) : null;
        java.sql.Date toDate = to != null ? java.sql.Date.valueOf(to) : null;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            int i = 1;
            ps.setObject(i++, eventId);
            ps.setObject(i++, eventId);
            ps.setDate(i++, fromDate);
            ps.setDate(i++, fromDate);
            ps.setDate(i++, toDate);
            ps.setDate(i, toDate);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<CountByStatusRow> out = new java.util.ArrayList<>();
                while (rs.next()) {
                    String statusStr = rs.getString("status");
                    TicketStatus status = statusStr != null ? TicketStatus.valueOf(statusStr.toUpperCase()) : null;
                    out.add(new CountByStatusRow(status, rs.getLong("cnt")));
                }
                return out;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count tickets by status eventId={} from={} to={}", eventId, from, to, e);
            return List.of();
        }
    }

    public List<CountByTypeRow> countByType(LocalDate from, LocalDate to, Long eventId) {
        String sql = """
                SELECT t.ticket_type AS ticket_type, COUNT(*) AS cnt
                FROM tickets t
                JOIN ticket_qr_codes q ON q.ticket_id = t.id
                JOIN sessions s ON s.id = t.session_id
                WHERE (?::bigint IS NULL OR s.event_id = ?::bigint)
                  AND (?::date IS NULL OR DATE(q.created_at) >= ?::date)
                  AND (?::date IS NULL OR DATE(q.created_at) <= ?::date)
                GROUP BY t.ticket_type
                ORDER BY cnt DESC
                """;
        java.sql.Date fromDate = from != null ? java.sql.Date.valueOf(from) : null;
        java.sql.Date toDate = to != null ? java.sql.Date.valueOf(to) : null;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            int i = 1;
            ps.setObject(i++, eventId);
            ps.setObject(i++, eventId);
            ps.setDate(i++, fromDate);
            ps.setDate(i++, fromDate);
            ps.setDate(i++, toDate);
            ps.setDate(i, toDate);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<CountByTypeRow> out = new java.util.ArrayList<>();
                while (rs.next()) {
                    String typeStr = rs.getString("ticket_type");
                    TicketType type = typeStr != null ? TicketType.valueOf(typeStr.toUpperCase()) : null;
                    out.add(new CountByTypeRow(type, rs.getLong("cnt")));
                }
                return out;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count tickets by type eventId={} from={} to={}", eventId, from, to, e);
            return List.of();
        }
    }

    /**
     * Registrations trend = count of tickets created per day (bucket on DATE(t.created_at)).
     */
    public List<RegistrationsPerDayRow> countRegistrationsPerDay(LocalDate from, LocalDate to, Long eventId) {
        String sql = """
                SELECT DATE(q.created_at) AS day, COUNT(*) AS cnt
                FROM tickets t
                JOIN ticket_qr_codes q ON q.ticket_id = t.id
                JOIN sessions s ON s.id = t.session_id
                WHERE (?::bigint IS NULL OR s.event_id = ?::bigint)
                  AND (?::date IS NULL OR DATE(q.created_at) >= ?::date)
                  AND (?::date IS NULL OR DATE(q.created_at) <= ?::date)
                GROUP BY DATE(q.created_at)
                ORDER BY day ASC
                """;
        java.sql.Date fromDate = from != null ? java.sql.Date.valueOf(from) : null;
        java.sql.Date toDate = to != null ? java.sql.Date.valueOf(to) : null;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            int i = 1;
            ps.setObject(i++, eventId);
            ps.setObject(i++, eventId);
            ps.setDate(i++, fromDate);
            ps.setDate(i++, fromDate);
            ps.setDate(i++, toDate);
            ps.setDate(i, toDate);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<RegistrationsPerDayRow> out = new java.util.ArrayList<>();
                while (rs.next()) {
                    java.sql.Date d = rs.getDate("day");
                    if (d != null) {
                        out.add(new RegistrationsPerDayRow(d.toLocalDate(), rs.getLong("cnt")));
                    }
                }
                return out;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count registrations per day eventId={} from={} to={}", eventId, from, to, e);
            return List.of();
        }
    }

    public List<RegistrationTrendRow> findRegistrationTrends(Long eventId, LocalDate from, LocalDate to) {
        String sql = """
                SELECT 
                    DATE(sch.created_at) AS period_date,
                    COUNT(*) AS registrations_count,
                    COUNT(DISTINCT t.attendee_id) AS unique_attendees_count,
                    COUNT(DISTINCT s.event_id) AS events_count
                FROM tickets t
                JOIN sessions s ON s.id = t.session_id
                JOIN schedules sch ON sch.attendee_id = t.attendee_id AND sch.session_id = t.session_id
                WHERE t.status IN ('ACTIVE','USED')
                  AND (?::bigint IS NULL OR s.event_id = ?::bigint)
                  AND (?::date IS NULL OR DATE(sch.created_at) >= ?::date)
                  AND (?::date IS NULL OR DATE(sch.created_at) <= ?::date)
                GROUP BY DATE(sch.created_at)
                ORDER BY period_date ASC
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            int paramIdx = 1;
            ps.setObject(paramIdx++, eventId);
            ps.setObject(paramIdx++, eventId);
            java.sql.Date fromDate = from != null ? java.sql.Date.valueOf(from) : null;
            ps.setDate(paramIdx++, fromDate);
            ps.setDate(paramIdx++, fromDate);
            java.sql.Date toDate = to != null ? java.sql.Date.valueOf(to) : null;
            ps.setDate(paramIdx++, toDate);
            ps.setDate(paramIdx, toDate);
            try (ResultSet rs = ps.executeQuery()) {
                List<RegistrationTrendRow> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    LocalDate periodDate = rs.getDate("period_date") != null ? rs.getDate("period_date").toLocalDate() : null;
                    if (periodDate != null) {
                        results.add(new RegistrationTrendRow(
                                periodDate,
                                rs.getLong("registrations_count"),
                                rs.getLong("unique_attendees_count"),
                                rs.getLong("events_count")
                        ));
                    }
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find registration trends for event {} from {} to {}", eventId, from, to, e);
            return List.of();
        }
    }

    public Optional<Ticket> findById(long id) {
        String sql = """
                SELECT t.*,
                       q.qr_code_data AS qr_code_data,
                       q.used_at AS used_at,
                       q.id AS qr_id,
                       q.code_string AS qr_code_string,
                       q.status AS qr_status,
                       q.expires_at AS qr_expires_at,
                       q.created_at AS qr_created_at
                FROM tickets t
                LEFT JOIN LATERAL (
                    SELECT q1.*
                    FROM ticket_qr_codes q1
                    WHERE q1.ticket_id = t.id
                    ORDER BY q1.created_at DESC
                    LIMIT 1
                ) q ON TRUE
                WHERE t.id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapTicket(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find ticket {}", id, e);
        }
        return Optional.empty();
    }

    public List<Ticket> findTicketsByAttendee(long attendeeId, TicketFilter filter) {
        String sql = """
                SELECT t.*,
                       q.qr_code_data AS qr_code_data,
                       q.used_at AS used_at,
                       q.id AS qr_id,
                       q.code_string AS qr_code_string,
                       q.status AS qr_status,
                       q.expires_at AS qr_expires_at,
                       q.created_at AS qr_created_at
                FROM tickets t
                JOIN sessions s ON s.id = t.session_id
                LEFT JOIN LATERAL (
                    SELECT q1.*
                    FROM ticket_qr_codes q1
                    WHERE q1.ticket_id = t.id
                    ORDER BY q1.created_at DESC
                    LIMIT 1
                ) q ON TRUE
                WHERE t.attendee_id = ?
                  AND (?::text IS NULL OR t.ticket_type = ?::ticket_type)
                  AND (?::text IS NULL OR t.status = ?::ticket_status)
                  AND (?::date IS NULL OR s.start_time::date >= ?::date)
                  AND (?::date IS NULL OR s.start_time::date <= ?::date)
                ORDER BY s.start_time ASC, t.id ASC
                """;
        TicketType type = filter != null ? filter.type() : null;
        TicketStatus status = filter != null ? filter.status() : null;
        LocalDate fromDate = filter != null ? filter.fromDate() : null;
        LocalDate toDate = filter != null ? filter.toDate() : null;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, attendeeId);
            ps.setString(2, type != null ? type.name() : null);
            ps.setString(3, type != null ? type.name() : null);
            ps.setString(4, status != null ? status.name() : null);
            ps.setString(5, status != null ? status.name() : null);
            ps.setObject(6, fromDate);
            ps.setObject(7, fromDate);
            ps.setObject(8, toDate);
            ps.setObject(9, toDate);
            return queryTickets(ps);
        } catch (SQLException e) {
            LOGGER.error("Failed to query tickets for attendee {}", attendeeId, e);
            return List.of();
        }
    }

    public List<Ticket> findTicketsByEvent(long eventId) {
        String sql = """
                SELECT t.*,
                       q.qr_code_data AS qr_code_data,
                       q.used_at AS used_at,
                       q.id AS qr_id,
                       q.code_string AS qr_code_string,
                       q.status AS qr_status,
                       q.expires_at AS qr_expires_at,
                       q.created_at AS qr_created_at
                FROM tickets t
                JOIN sessions s ON s.id = t.session_id
                LEFT JOIN LATERAL (
                    SELECT q1.*
                    FROM ticket_qr_codes q1
                    WHERE q1.ticket_id = t.id
                    ORDER BY q1.created_at DESC
                    LIMIT 1
                ) q ON TRUE
                WHERE s.event_id = ?
                ORDER BY t.id ASC
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            return queryTickets(ps);
        } catch (SQLException e) {
            LOGGER.error("Failed to query tickets for event {}", eventId, e);
            return List.of();
        }
    }

    public List<Ticket> findTicketsBySession(long sessionId) {
        String sql = """
                SELECT t.*,
                       q.qr_code_data AS qr_code_data,
                       q.used_at AS used_at,
                       q.id AS qr_id,
                       q.code_string AS qr_code_string,
                       q.status AS qr_status,
                       q.expires_at AS qr_expires_at,
                       q.created_at AS qr_created_at
                FROM tickets t
                LEFT JOIN LATERAL (
                    SELECT q1.*
                    FROM ticket_qr_codes q1
                    WHERE q1.ticket_id = t.id
                    ORDER BY q1.created_at DESC
                    LIMIT 1
                ) q ON TRUE
                WHERE t.session_id = ?
                ORDER BY t.id ASC
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            return queryTickets(ps);
        } catch (SQLException e) {
            LOGGER.error("Failed to query tickets for session {}", sessionId, e);
            return List.of();
        }
    }

    public int bulkGenerateTicketsForEvent(long eventId, TicketType type, BigDecimal price) {
        String insertTickets = """
                INSERT INTO tickets (ticket_type, price, status, attendee_id, session_id)
                SELECT ?::ticket_type,
                       ?,
                       'ACTIVE'::ticket_status,
                       sch.attendee_id,
                       s.id
                FROM schedules sch
                JOIN sessions s ON s.id = sch.session_id
                WHERE s.event_id = ?
                ON CONFLICT (attendee_id, session_id) DO NOTHING
                """;
        String selectMissingQr = """
                SELECT t.id
                FROM tickets t
                JOIN sessions s ON s.id = t.session_id
                WHERE s.event_id = ?
                  AND NOT EXISTS (SELECT 1 FROM ticket_qr_codes q WHERE q.ticket_id = t.id)
                ORDER BY t.id ASC
                """;
        String insertQr = """
                INSERT INTO ticket_qr_codes (ticket_id, qr_code_data, code_string, status, expires_at)
                VALUES (?, ?, ?, 'ACTIVE'::ticket_status, ?)
                """;
        try {
            connection.setAutoCommit(false);
            int inserted;
            try (PreparedStatement ps = connection.prepareStatement(insertTickets)) {
                ps.setString(1, (type != null ? type : TicketType.STANDARD).name());
                ps.setBigDecimal(2, price != null ? price : BigDecimal.ZERO);
                ps.setLong(3, eventId);
                inserted = ps.executeUpdate();
            }

            // Create QR rows for any tickets missing them
            try (PreparedStatement psSel = connection.prepareStatement(selectMissingQr)) {
                psSel.setLong(1, eventId);
                try (ResultSet rs = psSel.executeQuery()) {
                    while (rs.next()) {
                        long ticketId = rs.getLong("id");
                        try (PreparedStatement psIns = connection.prepareStatement(insertQr)) {
                            psIns.setLong(1, ticketId);
                            psIns.setBytes(2, "QR_PLACEHOLDER".getBytes());
                            psIns.setString(3, UUID.randomUUID().toString());
                            psIns.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now().plusDays(30)));
                            psIns.executeUpdate();
                        }
                    }
                }
            }

            connection.commit();
            return inserted;
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException ex) {
                LOGGER.warn("Failed to rollback bulk ticket generation", ex);
            }
            LOGGER.error("Failed to bulk generate tickets for event {}", eventId, e);
            throw new RuntimeException("Could not generate tickets", e);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                LOGGER.warn("Failed to reset autocommit", e);
            }
        }
    }

    public Map<TicketStatus, Integer> countAllTicketsByStatus() {
        String sql = "SELECT status, COUNT(*) AS cnt FROM tickets GROUP BY status";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            java.util.EnumMap<TicketStatus, Integer> map = new java.util.EnumMap<>(TicketStatus.class);
            while (rs.next()) {
                String statusStr = rs.getString("status");
                int cnt = rs.getInt("cnt");
                if (statusStr != null) {
                    map.put(TicketStatus.valueOf(statusStr.toUpperCase()), cnt);
                }
            }
            return map;
        } catch (SQLException e) {
            LOGGER.error("Failed to count tickets by status", e);
            return Map.of();
        }
    }
    // Backward-compat skeleton
    public List<Ticket> findAll() {
        String sql = """
                SELECT t.*,
                       q.qr_code_data AS qr_code_data,
                       q.used_at AS used_at,
                       q.id AS qr_id,
                       q.code_string AS qr_code_string,
                       q.status AS qr_status,
                       q.expires_at AS qr_expires_at,
                       q.created_at AS qr_created_at
                FROM tickets t
                LEFT JOIN LATERAL (
                    SELECT q1.*
                    FROM ticket_qr_codes q1
                    WHERE q1.ticket_id = t.id
                    ORDER BY q1.created_at DESC
                    LIMIT 1
                ) q ON TRUE
                ORDER BY t.id ASC
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            return queryTickets(ps);
        } catch (SQLException e) {
            LOGGER.error("Failed to query tickets", e);
            return List.of();
        }
    }

    public Ticket save(Ticket ticket) {
        if (ticket.getId() <= 0) {
            return createTicket(ticket);
        }
        throw new UnsupportedOperationException("Update ticket not supported; use updateTicketStatus");
    }

    public void delete(long id) {
        String sql = "DELETE FROM tickets WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to delete ticket {}", id, e);
            throw new RuntimeException("Could not delete ticket", e);
        }
    }

    private List<Ticket> queryTickets(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            java.util.ArrayList<Ticket> results = new java.util.ArrayList<>();
            while (rs.next()) {
                results.add(mapTicket(rs));
            }
            return results;
        }
    }

    private Ticket mapTicket(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        String typeStr = rs.getString("ticket_type");
        TicketType type = typeStr != null ? TicketType.valueOf(typeStr.toUpperCase()) : null;
        BigDecimal price = rs.getBigDecimal("price");
        String statusStr = rs.getString("status");
        TicketStatus status = statusStr != null ? TicketStatus.valueOf(statusStr.toUpperCase()) : null;
        long attendeeId = rs.getLong("attendee_id");
        long sessionId = rs.getLong("session_id");
        LocalDateTime cancelledAt = rs.getTimestamp("cancelled_at") != null ? rs.getTimestamp("cancelled_at").toLocalDateTime() : null;
        Ticket ticket = new Ticket(id, type, price, status, attendeeId, sessionId, null, null, cancelledAt);

        // Optional QR (joined columns)
        try {
            long qrId = rs.getLong("qr_id");
            if (!rs.wasNull()) {
                byte[] qrBytes = rs.getBytes("qr_code_data");
                String codeString = rs.getString("qr_code_string");
                String qrStatusStr = rs.getString("qr_status");
                TicketStatus qrStatus = qrStatusStr != null ? TicketStatus.valueOf(qrStatusStr.toUpperCase()) : null;
                LocalDateTime expiresAt = rs.getTimestamp("qr_expires_at") != null ? rs.getTimestamp("qr_expires_at").toLocalDateTime() : null;
                LocalDateTime usedAt = rs.getTimestamp("used_at") != null ? rs.getTimestamp("used_at").toLocalDateTime() : null;
                LocalDateTime createdAt = rs.getTimestamp("qr_created_at") != null ? rs.getTimestamp("qr_created_at").toLocalDateTime() : null;
                TicketQrCode qr = new TicketQrCode(qrId, id, qrBytes, codeString, qrStatus, expiresAt, usedAt, createdAt);
                ticket.setQrCode(qr);
            }
        } catch (SQLException ignored) {
            // No QR columns in this query
        }
        return ticket;
    }
}

