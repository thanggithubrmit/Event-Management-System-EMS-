package com.groupX.ems.repositories;

/**
 * @author 13
 */

import com.groupX.ems.models.Ticket;
import com.groupX.ems.models.enums.TicketStatus;
import com.groupX.ems.models.enums.TicketType;
import com.groupX.ems.models.filters.TicketFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class TicketRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(TicketRepository.class);
    private final Connection connection;

    public TicketRepository(Connection connection) {
        this.connection = connection;
    }

    public Ticket createTicket(Ticket ticket) {
        String sql = """
                INSERT INTO tickets (ticket_type, price, status, attendee_id, session_id, qr_code_data)
                VALUES (?::ticket_type, ?, ?::ticket_status, ?, ?, ?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            TicketType type = ticket.getType() != null ? ticket.getType() : TicketType.STANDARD;
            TicketStatus status = ticket.getStatus() != null ? ticket.getStatus() : TicketStatus.ACTIVE;
            ps.setString(1, type.name());
            ps.setBigDecimal(2, ticket.getPrice() != null ? ticket.getPrice() : BigDecimal.ZERO);
            ps.setString(3, status.name());
            ps.setLong(4, ticket.getAttendeeId());
            ps.setLong(5, ticket.getSessionId());
            ps.setBytes(6, ticket.getQrCodeData() != null ? ticket.getQrCodeData() : new byte[0]);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    ticket.setId(keys.getLong(1));
                }
            }
            return ticket;
        } catch (SQLException e) {
            LOGGER.error("Failed to create ticket for attendee {} session {}", ticket.getAttendeeId(), ticket.getSessionId(), e);
            throw new RuntimeException("Could not create ticket", e);
        }
    }

    public void updateTicketStatus(long ticketId, TicketStatus status) {
        String sql = """
                UPDATE tickets
                SET status = ?::ticket_status,
                    used_at = CASE WHEN ?::ticket_status = 'USED' THEN NOW() ELSE used_at END,
                    cancelled_at = CASE WHEN ?::ticket_status = 'CANCELLED' THEN NOW() ELSE cancelled_at END
                WHERE id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, status.name());
            ps.setString(3, status.name());
            ps.setLong(4, ticketId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to update ticket status {}", ticketId, e);
            throw new RuntimeException("Could not update ticket status", e);
        }
    }

    public Optional<Ticket> findById(long id) {
        String sql = "SELECT * FROM tickets WHERE id = ?";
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
                SELECT t.*
                FROM tickets t
                JOIN sessions s ON s.id = t.session_id
                WHERE t.attendee_id = ?
                  AND (? IS NULL OR t.ticket_type = ?::ticket_type)
                  AND (? IS NULL OR t.status = ?::ticket_status)
                  AND (? IS NULL OR s.start_time::date >= ?)
                  AND (? IS NULL OR s.start_time::date <= ?)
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
                SELECT t.*
                FROM tickets t
                JOIN sessions s ON s.id = t.session_id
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
        String sql = "SELECT * FROM tickets WHERE session_id = ? ORDER BY id ASC";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            return queryTickets(ps);
        } catch (SQLException e) {
            LOGGER.error("Failed to query tickets for session {}", sessionId, e);
            return List.of();
        }
    }

    public int bulkGenerateTicketsForEvent(long eventId, TicketType type, BigDecimal price) {
        String sql = """
                INSERT INTO tickets (ticket_type, price, status, attendee_id, session_id, qr_code_data)
                SELECT ?::ticket_type,
                       ?,
                       'ACTIVE'::ticket_status,
                       sch.attendee_id,
                       s.id,
                       ''::bytea
                FROM schedules sch
                JOIN sessions s ON s.id = sch.session_id
                WHERE s.event_id = ?
                ON CONFLICT (attendee_id, session_id) DO NOTHING
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, (type != null ? type : TicketType.STANDARD).name());
            ps.setBigDecimal(2, price != null ? price : BigDecimal.ZERO);
            ps.setLong(3, eventId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to bulk generate tickets for event {}", eventId, e);
            throw new RuntimeException("Could not generate tickets", e);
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
        String sql = "SELECT * FROM tickets ORDER BY id ASC";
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
        byte[] qr = rs.getBytes("qr_code_data");
        LocalDateTime usedAt = rs.getTimestamp("used_at") != null ? rs.getTimestamp("used_at").toLocalDateTime() : null;
        LocalDateTime cancelledAt = rs.getTimestamp("cancelled_at") != null ? rs.getTimestamp("cancelled_at").toLocalDateTime() : null;
        return new Ticket(id, type, price, status, attendeeId, sessionId, qr, usedAt, cancelledAt);
    }
}

