package com.group3.ems.repositories;

/**
 * @author group3
 */

import com.group3.ems.models.Event;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.EventType;
import com.group3.ems.models.enums.TicketStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.ArrayList;

public class EventRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(EventRepository.class);
    private final Connection connection;

    public record EventAdminOverviewRow(long id,
                                        String name,
                                        EventType eventType,
                                        EventStatus status,
                                        LocalDate startDate,
                                        LocalDate endDate,
                                        String location,
                                        int sessionCount,
                                        int registrationCount,
                                        int activeTicketCount,
                                        int usedTicketCount,
                                        int cancelledTicketCount,
                                        int presenterCount,
                                        int totalCapacity,
                                        double occupancyPercent) {
    }

    public record EventAttendanceAggRow(
            long eventId,
            String eventName,
            long attendeeCount,
            long totalCapacity
    ) {
    }

    public record EventPerformanceRow(
            long eventId,
            String eventName,
            EventType eventType,
            EventStatus status,
            long attendanceCount,
            long totalCapacity
    ) {
    }

    /**
     * Lightweight stats for visitor-facing event cards/details.
     *
     * registeredCount: distinct attendees registered across any (non-cancelled) session of the event.
     * capacity: total capacity across (non-cancelled) sessions; falls back to events.capacity if session total is 0.
     */
    public record PublicEventStats(int registeredCount, int capacity) {
    }

    public EventRepository(Connection connection) {
        this.connection = connection;
    }

    public Optional<Event> findById(long id) {
        String sql = """
                SELECT e.*
                FROM events e
                WHERE e.id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapEvent(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find event {}", id, e);
        }
        return Optional.empty();
    }

    public List<Event> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        String sql = """
                SELECT e.*
                FROM events e
                WHERE e.id = ANY (?)
                """;
        List<Event> results = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            java.sql.Array arr = connection.createArrayOf("bigint", ids.toArray());
            ps.setArray(1, arr);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapEvent(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find events by ids {}", ids, e);
        }
        return results;
    }

    public Map<Long, PublicEventStats> findPublicEventStatsByEventIds(List<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return Map.of();
        }
        String sql = """
                SELECT e.id AS event_id,
                       COALESCE(NULLIF(sess.total_capacity, 0), e.capacity, 0) AS capacity,
                       COALESCE(reg.registration_count, 0) AS registered_count
                FROM events e
                LEFT JOIN LATERAL (
                    SELECT COALESCE(SUM(s.capacity), 0) AS total_capacity
                    FROM sessions s
                    WHERE s.event_id = e.id
                      AND s.status != 'CANCELLED'::session_status
                ) sess ON TRUE
                LEFT JOIN LATERAL (
                    SELECT COUNT(DISTINCT sch.attendee_id) AS registration_count
                    FROM schedules sch
                    JOIN sessions s ON s.id = sch.session_id
                    WHERE s.event_id = e.id
                      AND s.status != 'CANCELLED'::session_status
                ) reg ON TRUE
                WHERE e.id = ANY (?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setArray(1, connection.createArrayOf("bigint", eventIds.toArray()));
            try (ResultSet rs = ps.executeQuery()) {
                java.util.HashMap<Long, PublicEventStats> map = new java.util.HashMap<>();
                while (rs.next()) {
                    long eventId = rs.getLong("event_id");
                    int cap = rs.getInt("capacity");
                    int registered = rs.getInt("registered_count");
                    map.put(eventId, new PublicEventStats(registered, cap));
                }
                return map;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to load public event stats for ids {}", eventIds, e);
            return Map.of();
        }
    }

    public List<Event> findAll() {
        return findAllEvents();
    }

    public List<Event> findAllEvents() {
        String sql = "SELECT e.* FROM events e WHERE e.status != 'CANCELLED'::event_status ORDER BY e.start_date ASC, e.id ASC";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            java.util.ArrayList<Event> results = new java.util.ArrayList<>();
            while (rs.next()) {
                results.add(mapEvent(rs));
            }
            return results;
        } catch (SQLException e) {
            LOGGER.error("Failed to load all events", e);
            return List.of();
        }
    }

    public List<Event> findAllEventsIncludingCancelled() {
        String sql = "SELECT e.* FROM events e ORDER BY e.start_date ASC, e.id ASC";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            java.util.ArrayList<Event> results = new java.util.ArrayList<>();
            while (rs.next()) {
                results.add(mapEvent(rs));
            }
            return results;
        } catch (SQLException e) {
            LOGGER.error("Failed to load all events including cancelled", e);
            return List.of();
        }
    }

    public long countAll() {
        String sql = "SELECT COUNT(*) FROM events WHERE status != 'CANCELLED'::event_status";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            LOGGER.error("Failed to count events", e);
            return 0L;
        }
    }

    public Map<EventStatus, Long> countByStatus() {
        String sql = "SELECT status, COUNT(*) AS cnt FROM events GROUP BY status";
        Map<EventStatus, Long> result = new java.util.EnumMap<>(EventStatus.class);
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String statusStr = rs.getString("status");
                long cnt = rs.getLong("cnt");
                if (statusStr != null) {
                    try {
                        EventStatus status = EventStatus.valueOf(statusStr.toUpperCase());
                        result.put(status, cnt);
                    } catch (IllegalArgumentException e) {
                        LOGGER.warn("Unknown event status in database: {}", statusStr);
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count events by status", e);
        }
        return result;
    }

    public Map<EventStatus, Long> countByStatus(LocalDate from, LocalDate to) {
        String sql = """
                SELECT status, COUNT(*) AS cnt
                FROM events
                WHERE (?::date IS NULL OR start_date >= ?::date)
                  AND (?::date IS NULL OR start_date <= ?::date)
                GROUP BY status
                """;
        java.sql.Date fromDate = from != null ? java.sql.Date.valueOf(from) : null;
        java.sql.Date toDate = to != null ? java.sql.Date.valueOf(to) : null;
        Map<EventStatus, Long> result = new java.util.EnumMap<>(EventStatus.class);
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
                            EventStatus status = EventStatus.valueOf(statusStr.toUpperCase());
                            result.put(status, cnt);
                        } catch (IllegalArgumentException e) {
                            LOGGER.warn("Unknown event status in database: {}", statusStr);
                        }
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count events by status from={} to={}", from, to, e);
        }
        return result;
    }

    public Map<EventType, Long> countByType(LocalDate from, LocalDate to) {
        String sql = """
                SELECT type, COUNT(*) AS cnt
                FROM events
                WHERE (?::date IS NULL OR start_date >= ?::date)
                  AND (?::date IS NULL OR start_date <= ?::date)
                GROUP BY type
                """;
        java.sql.Date fromDate = from != null ? java.sql.Date.valueOf(from) : null;
        java.sql.Date toDate = to != null ? java.sql.Date.valueOf(to) : null;
        Map<EventType, Long> result = new java.util.EnumMap<>(EventType.class);
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDate(1, fromDate);
            ps.setDate(2, fromDate);
            ps.setDate(3, toDate);
            ps.setDate(4, toDate);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String typeStr = rs.getString("type");
                    long cnt = rs.getLong("cnt");
                    if (typeStr != null) {
                        try {
                            EventType type = EventType.valueOf(typeStr.toUpperCase());
                            result.put(type, cnt);
                        } catch (IllegalArgumentException e) {
                            LOGGER.warn("Unknown event type in database: {}", typeStr);
                        }
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count events by type from={} to={}", from, to, e);
        }
        return result;
    }

    /**
     * Attendance = count of ACTIVE tickets created per event, in optional date range and optional event filter.
     * Date filters are applied on DATE(q.created_at) where q is the ticket_qr_codes row created when the ticket is created.
     */
    public List<EventAttendanceAggRow> findEventAttendance(LocalDate from, LocalDate to, Long eventId) {
        String sql = """
                SELECT e.id AS event_id,
                       e.name AS event_name,
                       COALESCE(att.attendee_count, 0) AS attendee_count,
                       COALESCE(cap.total_capacity, 0) AS total_capacity
                FROM events e
                LEFT JOIN (
                    SELECT s.event_id,
                           COALESCE(SUM(s.capacity), 0) AS total_capacity
                    FROM sessions s
                    GROUP BY s.event_id
                ) cap ON cap.event_id = e.id
                LEFT JOIN (
                    SELECT s.event_id,
                           COUNT(*) AS attendee_count
                    FROM tickets t
                    JOIN ticket_qr_codes q ON q.ticket_id = t.id
                    JOIN sessions s ON s.id = t.session_id
                    WHERE t.status = 'ACTIVE'::ticket_status
                      AND (?::date IS NULL OR DATE(q.created_at) >= ?::date)
                      AND (?::date IS NULL OR DATE(q.created_at) <= ?::date)
                    GROUP BY s.event_id
                ) att ON att.event_id = e.id
                WHERE (?::bigint IS NULL OR e.id = ?::bigint)
                ORDER BY attendee_count DESC, e.id ASC
                """;
        java.sql.Date fromDate = from != null ? java.sql.Date.valueOf(from) : null;
        java.sql.Date toDate = to != null ? java.sql.Date.valueOf(to) : null;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDate(1, fromDate);
            ps.setDate(2, fromDate);
            ps.setDate(3, toDate);
            ps.setDate(4, toDate);
            ps.setObject(5, eventId);
            ps.setObject(6, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                ArrayList<EventAttendanceAggRow> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(new EventAttendanceAggRow(
                            rs.getLong("event_id"),
                            rs.getString("event_name"),
                            rs.getLong("attendee_count"),
                            rs.getLong("total_capacity")
                    ));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find event attendance from {} to {} eventId {}", from, to, eventId, e);
            return List.of();
        }
    }

    public List<EventPerformanceRow> findEventPerformance(LocalDate from, LocalDate to, int limit) {
        String sql = """
                SELECT e.id AS event_id,
                       e.name AS event_name,
                       e.type AS event_type,
                       e.status AS event_status,
                       COALESCE(att.cnt, 0) AS attendance_count,
                       COALESCE(cap.total_capacity, 0) AS total_capacity
                FROM events e
                LEFT JOIN LATERAL (
                    SELECT COUNT(*) AS cnt
                    FROM tickets t
                    JOIN ticket_qr_codes q ON q.ticket_id = t.id
                    JOIN sessions s ON s.id = t.session_id
                    WHERE s.event_id = e.id
                      AND t.status IN ('ACTIVE'::ticket_status,'USED'::ticket_status)
                      AND (?::date IS NULL OR DATE(q.created_at) >= ?::date)
                      AND (?::date IS NULL OR DATE(q.created_at) <= ?::date)
                ) att ON TRUE
                LEFT JOIN LATERAL (
                    SELECT COALESCE(SUM(s.capacity), 0) AS total_capacity
                    FROM sessions s
                    WHERE s.event_id = e.id
                ) cap ON TRUE
                WHERE (?::date IS NULL OR e.start_date >= ?::date)
                  AND (?::date IS NULL OR e.start_date <= ?::date)
                ORDER BY attendance_count DESC, e.id ASC
                LIMIT ?
                """;
        java.sql.Date fromDate = from != null ? java.sql.Date.valueOf(from) : null;
        java.sql.Date toDate = to != null ? java.sql.Date.valueOf(to) : null;
        int lim = limit > 0 ? limit : 10;
        List<EventPerformanceRow> out = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            int i = 1;
            ps.setDate(i++, fromDate);
            ps.setDate(i++, fromDate);
            ps.setDate(i++, toDate);
            ps.setDate(i++, toDate);
            ps.setDate(i++, fromDate);
            ps.setDate(i++, fromDate);
            ps.setDate(i++, toDate);
            ps.setDate(i++, toDate);
            ps.setInt(i, lim);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String typeStr = rs.getString("event_type");
                    EventType type = typeStr != null ? EventType.valueOf(typeStr.toUpperCase()) : null;
                    String statusStr = rs.getString("event_status");
                    EventStatus status = statusStr != null ? EventStatus.valueOf(statusStr.toUpperCase()) : null;
                    out.add(new EventPerformanceRow(
                            rs.getLong("event_id"),
                            rs.getString("event_name"),
                            type,
                            status,
                            rs.getLong("attendance_count"),
                            rs.getLong("total_capacity")
                    ));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find event performance from {} to {}", from, to, e);
            return List.of();
        }
        return out;
    }

    public long countUpcoming(LocalDate fromDate) {
        String sql = """
                SELECT COUNT(*)
                FROM events e
                WHERE e.status IN ('SCHEDULED','ONGOING')
                  AND (?::date IS NULL OR e.start_date >= ?::date)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            Date d = fromDate != null ? Date.valueOf(fromDate) : null;
            ps.setDate(1, d);
            ps.setDate(2, d);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count upcoming events from {}", fromDate, e);
            return 0L;
        }
    }

    public List<Event> findByFilters(EventType type, EventStatus status) {
        return findByFilters(type, status, null);
    }

    public List<Event> findByFilters(EventType type, EventStatus status, String searchText) {
        String sql = """
                SELECT e.*
                FROM events e
                WHERE (? IS NULL OR e.type = ?::event_type)
                  AND ((? IS NULL AND e.status != 'CANCELLED'::event_status) OR (? IS NOT NULL AND e.status = ?::event_status))
                  AND (
                        ?::text IS NULL
                        OR ?::text = ''
                        OR LOWER(e.name) LIKE LOWER(?::text)
                        OR LOWER(COALESCE(e.location,'')) LIKE LOWER(?::text)
                  )
                ORDER BY e.start_date ASC, e.id ASC
                """;
        String s = searchText != null ? searchText.trim() : null;
        String pattern = (s != null && !s.isBlank()) ? "%" + s + "%" : null;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, type != null ? type.name() : null);
            ps.setString(2, type != null ? type.name() : null);
            ps.setString(3, status != null ? status.name() : null);
            ps.setString(4, status != null ? status.name() : null);
            ps.setString(5, status != null ? status.name() : null);
            ps.setString(6, s);
            ps.setString(7, s);
            ps.setString(8, pattern);
            ps.setString(9, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<Event> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    results.add(mapEvent(rs));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to filter events type={} status={} search={}", type, status, searchText, e);
            return List.of();
        }
    }

    public List<EventAdminOverviewRow> findAdminOverviewRows(EventType type, EventStatus status, String searchText) {
        String sql = """
                SELECT e.id,
                       e.name,
                       e.type,
                       e.status,
                       e.start_date,
                       e.end_date,
                       e.location,
                       COALESCE(sess.session_count, 0) AS session_count,
                       COALESCE(reg.registration_count, 0) AS registration_count,
                       COALESCE(tk.active_ticket_count, 0) AS active_ticket_count,
                       COALESCE(tk.used_ticket_count, 0) AS used_ticket_count,
                       COALESCE(tk.cancelled_ticket_count, 0) AS cancelled_ticket_count,
                       COALESCE(pr.presenter_count, 0) AS presenter_count,
                       COALESCE(sess.total_capacity, 0) AS total_capacity,
                       CASE
                           WHEN COALESCE(sess.total_capacity, 0) > 0
                               THEN ROUND((COALESCE(reg.registration_count, 0)::numeric / sess.total_capacity) * 100.0, 2)
                           ELSE 0
                       END AS occupancy_percent
                FROM events e
                LEFT JOIN LATERAL (
                    SELECT COUNT(*) AS session_count,
                           COALESCE(SUM(s.capacity), 0) AS total_capacity
                    FROM sessions s
                    WHERE s.event_id = e.id
                ) sess ON TRUE
                LEFT JOIN LATERAL (
                    SELECT COUNT(DISTINCT sch.attendee_id) AS registration_count
                    FROM schedules sch
                    JOIN sessions s ON s.id = sch.session_id
                    WHERE s.event_id = e.id
                ) reg ON TRUE
                LEFT JOIN LATERAL (
                    SELECT COUNT(*) FILTER (WHERE t.status = 'ACTIVE') AS active_ticket_count,
                           COUNT(*) FILTER (WHERE t.status = 'USED') AS used_ticket_count,
                           COUNT(*) FILTER (WHERE t.status = 'CANCELLED') AS cancelled_ticket_count
                    FROM tickets t
                    JOIN sessions s ON s.id = t.session_id
                    WHERE s.event_id = e.id
                ) tk ON TRUE
                LEFT JOIN LATERAL (
                    SELECT COUNT(DISTINCT sp.presenter_id) AS presenter_count
                    FROM session_presenters sp
                    JOIN sessions s ON s.id = sp.session_id
                    WHERE s.event_id = e.id
                ) pr ON TRUE
                WHERE (? IS NULL OR e.type = ?::event_type)
                  AND (? IS NULL OR e.status = ?::event_status)
                  AND (
                        ?::text IS NULL
                        OR ?::text = ''
                        OR LOWER(e.name) LIKE LOWER(?::text)
                        OR LOWER(COALESCE(e.location, '')) LIKE LOWER(?::text)
                  )
                ORDER BY e.start_date ASC, e.id ASC
                """;
        String s = searchText != null ? searchText.trim() : null;
        String pattern = (s != null && !s.isBlank()) ? "%" + s + "%" : null;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, type != null ? type.name() : null);
            ps.setString(2, type != null ? type.name() : null);
            ps.setString(3, status != null ? status.name() : null);
            ps.setString(4, status != null ? status.name() : null);
            ps.setString(5, s);
            ps.setString(6, s);
            ps.setString(7, pattern);
            ps.setString(8, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<EventAdminOverviewRow> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    long id = rs.getLong("id");
                    String name = rs.getString("name");
                    String typeStr = rs.getString("type");
                    EventType t = typeStr != null ? EventType.valueOf(typeStr.toUpperCase()) : null;
                    String statusStr = rs.getString("status");
                    EventStatus st = statusStr != null ? EventStatus.valueOf(statusStr.toUpperCase()) : null;
                    LocalDate startDate = rs.getDate("start_date") != null ? rs.getDate("start_date").toLocalDate() : null;
                    LocalDate endDate = rs.getDate("end_date") != null ? rs.getDate("end_date").toLocalDate() : null;
                    String location = rs.getString("location");
                    int sessionCount = rs.getInt("session_count");
                    int registrationCount = rs.getInt("registration_count");
                    int activeTicketCount = rs.getInt("active_ticket_count");
                    int usedTicketCount = rs.getInt("used_ticket_count");
                    int cancelledTicketCount = rs.getInt("cancelled_ticket_count");
                    int presenterCount = rs.getInt("presenter_count");
                    int totalCapacity = rs.getInt("total_capacity");
                    double occupancyPercent = rs.getDouble("occupancy_percent");
                    results.add(new EventAdminOverviewRow(
                            id, name, t, st, startDate, endDate, location,
                            sessionCount, registrationCount,
                            activeTicketCount, usedTicketCount, cancelledTicketCount,
                            presenterCount, totalCapacity, occupancyPercent
                    ));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to query event admin overview rows", e);
            return List.of();
        }
    }

    public void deleteByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        String sql = "UPDATE events SET status = 'CANCELLED'::event_status, updated_at = NOW() WHERE id = ANY (?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setArray(1, connection.createArrayOf("bigint", ids.toArray()));
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to cancel events by ids {}", ids, e);
            throw new RuntimeException("Could not cancel events", e);
        }
    }

    public List<Event> findPublicEvents(String eventType,
                                        LocalDate startDate,
                                        LocalDate endDate,
                                        String location,
                                        boolean onlyAvailable) {
        return findPublicEvents(eventType, startDate, endDate, location, onlyAvailable, null);
    }

    public List<Event> findPublicEvents(String eventType,
                                        LocalDate startDate,
                                        LocalDate endDate,
                                        String location,
                                        boolean onlyAvailable,
                                        String searchText) {
        return findPublicEventsPaged(eventType, startDate, endDate, location, onlyAvailable, searchText, 0, 0);
    }

    /**
     * Public events query with optional paging.
     * If limit <= 0, returns all matching rows (legacy behavior).
     */
    public List<Event> findPublicEventsPaged(String eventType,
                                            LocalDate startDate,
                                            LocalDate endDate,
                                            String location,
                                            boolean onlyAvailable,
                                            String searchText,
                                            int limit,
                                            int offset) {
        String sql = """
                SELECT e.*
                FROM events e
                LEFT JOIN (
                    SELECT s.event_id,
                           MIN(DATE(s.start_time)) AS min_session_date,
                           MAX(DATE(s.end_time))   AS max_session_date
                    FROM sessions s
                    WHERE s.status != 'CANCELLED'::session_status
                    GROUP BY s.event_id
                ) sr ON sr.event_id = e.id
                WHERE e.status IN ('SCHEDULED','ONGOING')
                  AND (? = FALSE OR e.status = 'SCHEDULED'::event_status)
                  AND (?::text IS NULL OR ?::text = '' OR ?::text = 'All types' OR e.type = ?::event_type)
                  -- Date filter uses session date range when sessions exist; otherwise falls back to event date range.
                  AND (?::date IS NULL OR COALESCE(sr.max_session_date, e.end_date) >= ?::date)
                  AND (?::date IS NULL OR COALESCE(sr.min_session_date, e.start_date) <= ?::date)
                  AND (?::text IS NULL OR ?::text = '' OR LOWER(e.location) LIKE LOWER(?::text))
                  AND (
                        ?::text IS NULL
                        OR ?::text = ''
                        OR (
                            LOWER(e.name) LIKE LOWER(?::text)
                            OR LOWER(COALESCE(e.description,'')) LIKE LOWER(?::text)
                            OR LOWER(e.location) LIKE LOWER(?::text)
                        )
                  )
                  AND (
                        ? = FALSE
                        OR EXISTS (
                            SELECT 1
                            FROM sessions s
                            LEFT JOIN tickets t
                              ON t.session_id = s.id
                             AND t.status IN ('ACTIVE'::ticket_status,'USED'::ticket_status)
                            WHERE s.event_id = e.id
                            GROUP BY s.id, s.capacity
                            HAVING (s.capacity = 0) OR (s.capacity - COUNT(t.id)) > 0
                        )
                  )
                ORDER BY e.start_date ASC, e.id ASC
                """ + (limit > 0 ? "\nLIMIT ? OFFSET ?\n" : "");
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            // onlyAvailable implies "open for registration" -> scheduled events only
            ps.setBoolean(1, onlyAvailable);
            // type
            ps.setString(2, eventType);
            ps.setString(3, eventType);
            ps.setString(4, eventType);
            ps.setString(5, eventType != null ? eventType.trim().toUpperCase() : null);
            // startDate
            java.sql.Date start = startDate != null ? java.sql.Date.valueOf(startDate) : null;
            ps.setDate(6, start);
            ps.setDate(7, start);
            // endDate
            java.sql.Date end = endDate != null ? java.sql.Date.valueOf(endDate) : null;
            ps.setDate(8, end);
            ps.setDate(9, end);
            // location (ILIKE pattern)
            ps.setString(10, location);
            ps.setString(11, location);
            ps.setString(12, location != null ? "%" + location.trim() + "%" : null);
            // search
            ps.setString(13, searchText);
            ps.setString(14, searchText);
            String searchPattern = (searchText != null && !searchText.isBlank()) ? "%" + searchText.trim() + "%" : null;
            ps.setString(15, searchPattern);
            ps.setString(16, searchPattern);
            ps.setString(17, searchPattern);
            // onlyAvailable flag (capacity check)
            ps.setBoolean(18, onlyAvailable);
            if (limit > 0) {
                ps.setInt(19, limit);
                ps.setInt(20, Math.max(0, offset));
            }

            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<Event> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    results.add(mapEvent(rs));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to query public events", e);
            return List.of();
        }
    }

    public Event save(Event event) {
        if (event.getId() <= 0) {
            return createEvent(event);
        }
        return updateEvent(event);
    }

    public Event createEvent(Event event) {
        String sql = """
                INSERT INTO events (name, type, description, start_date, end_date, location, status, capacity)
                VALUES (?, ?::event_type, ?, ?, ?, ?, ?::event_status, ?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            bindEvent(ps, event, false);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    event.setId(keys.getLong(1));
                }
            }
            return event;
        } catch (SQLException e) {
            LOGGER.error("Failed to create event {}", event != null ? event.getName() : null, e);
            throw SqlExceptionMapper.map(e, "Could not create event");
        }
    }

    public Event updateEvent(Event event) {
        String sql = """
                UPDATE events
                SET name = ?,
                    type = ?::event_type,
                    description = ?,
                    start_date = ?,
                    end_date = ?,
                    location = ?,
                    status = ?::event_status,
                    capacity = ?,
                    updated_at = NOW()
                WHERE id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindEvent(ps, event, true);
            ps.executeUpdate();
            return event;
        } catch (SQLException e) {
            LOGGER.error("Failed to update event {}", event != null ? event.getId() : null, e);
            throw SqlExceptionMapper.map(e, "Could not update event");
        }
    }

    public void deleteEvent(long eventId) {
        String sql = "UPDATE events SET status = 'CANCELLED'::event_status, updated_at = NOW() WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to cancel event {}", eventId, e);
            throw SqlExceptionMapper.map(e, "Could not cancel event");
        }
    }

    public List<Event> findEventsForAttendee(long attendeeId) {
        String sql = """
                SELECT DISTINCT e.*
                FROM schedules sch
                JOIN sessions s ON s.id = sch.session_id
                JOIN events e ON e.id = s.event_id
                WHERE sch.attendee_id = ?
                ORDER BY e.start_date ASC, e.id ASC
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, attendeeId);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<Event> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    results.add(mapEvent(rs));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find events for attendee {}", attendeeId, e);
            return List.of();
        }
    }

    public List<Event> findEventsForPresenter(long presenterId) {
        String sql = """
                SELECT DISTINCT e.*
                FROM session_presenters sp
                JOIN sessions s ON s.id = sp.session_id
                JOIN events e ON e.id = s.event_id
                WHERE sp.presenter_id = ?
                ORDER BY e.start_date ASC, e.id ASC
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, presenterId);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<Event> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    results.add(mapEvent(rs));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find events for presenter {}", presenterId, e);
            return List.of();
        }
    }

    public int countAttendeesForEvent(long eventId) {
        String sql = """
                SELECT COUNT(DISTINCT sch.attendee_id)
                FROM schedules sch
                JOIN sessions s ON s.id = sch.session_id
                WHERE s.event_id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count attendees for event {}", eventId, e);
            return 0;
        }
    }

    public Map<Long, Integer> countAttendeesPerSession(long eventId) {
        String sql = """
                SELECT s.id AS session_id, COUNT(DISTINCT sch.attendee_id) AS attendee_count
                FROM sessions s
                LEFT JOIN schedules sch ON sch.session_id = s.id
                WHERE s.event_id = ?
                GROUP BY s.id
                ORDER BY s.id
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.LinkedHashMap<Long, Integer> map = new java.util.LinkedHashMap<>();
                while (rs.next()) {
                    map.put(rs.getLong("session_id"), rs.getInt("attendee_count"));
                }
                return map;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count attendees per session for event {}", eventId, e);
            return Map.of();
        }
    }

    public int countTicketsForEvent(long eventId) {
        String sql = """
                SELECT COUNT(t.id)
                FROM tickets t
                JOIN sessions s ON s.id = t.session_id
                WHERE s.event_id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count tickets for event {}", eventId, e);
            return 0;
        }
    }

    public Map<TicketStatus, Integer> countTicketsByStatusForEvent(long eventId) {
        String sql = """
                SELECT t.status, COUNT(*) AS cnt
                FROM tickets t
                JOIN sessions s ON s.id = t.session_id
                WHERE s.event_id = ?
                GROUP BY t.status
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.EnumMap<TicketStatus, Integer> map = new java.util.EnumMap<>(TicketStatus.class);
                while (rs.next()) {
                    String statusStr = rs.getString("status");
                    int cnt = rs.getInt("cnt");
                    if (statusStr != null) {
                        map.put(TicketStatus.valueOf(statusStr.toUpperCase()), cnt);
                    }
                }
                return map;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count tickets by status for event {}", eventId, e);
            return Map.of();
        }
    }

    public record EventTypeSummaryRow(EventType eventType, long eventCount, long totalRegistrations) {
    }

    public List<EventTypeSummaryRow> findEventTypeSummary(LocalDate from, LocalDate to) {
        String sql = """
                SELECT 
                    e.type AS event_type,
                    COUNT(DISTINCT e.id) AS event_count,
                    COUNT(DISTINCT t.attendee_id) AS total_registrations
                FROM events e
                LEFT JOIN sessions s ON s.event_id = e.id AND s.status != 'CANCELLED'::session_status
                LEFT JOIN tickets t ON t.session_id = s.id AND t.status IN ('ACTIVE','USED')
                WHERE (? IS NULL OR e.start_date >= ?)
                  AND (? IS NULL OR e.start_date <= ?)
                GROUP BY e.type
                ORDER BY e.type
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            int paramIdx = 1;
            ps.setObject(paramIdx++, from);
            ps.setObject(paramIdx++, from);
            ps.setObject(paramIdx++, to);
            ps.setObject(paramIdx, to);
            try (ResultSet rs = ps.executeQuery()) {
                List<EventTypeSummaryRow> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    String typeStr = rs.getString("event_type");
                    if (typeStr != null) {
                        EventType eventType = EventType.valueOf(typeStr.toUpperCase());
                        results.add(new EventTypeSummaryRow(
                                eventType,
                                rs.getLong("event_count"),
                                rs.getLong("total_registrations")
                        ));
                    }
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find event type summary from {} to {}", from, to, e);
            return List.of();
        }
    }

    private void bindEvent(PreparedStatement ps, Event event, boolean includeId) throws SQLException {
        ps.setString(1, event.getName());
        ps.setString(2, event.getType() != null ? event.getType().name() : null);
        ps.setString(3, event.getDescription());
        ps.setObject(4, event.getStartDate());
        ps.setObject(5, event.getEndDate());
        ps.setString(6, event.getLocation());
        ps.setString(7, event.getStatus() != null ? event.getStatus().name() : EventStatus.SCHEDULED.name());
        ps.setObject(8, event.getCapacity());
        if (includeId) {
            ps.setLong(9, event.getId());
        }
    }

    private Event mapEvent(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        String name = rs.getString("name");
        String typeStr = rs.getString("type");
        EventType type = typeStr != null ? EventType.valueOf(typeStr.toUpperCase()) : null;
        String description = rs.getString("description");
        LocalDate startDate = rs.getDate("start_date") != null ? rs.getDate("start_date").toLocalDate() : null;
        LocalDate endDate = rs.getDate("end_date") != null ? rs.getDate("end_date").toLocalDate() : null;
        String location = rs.getString("location");
        String statusStr = rs.getString("status");
        EventStatus status = statusStr != null ? EventStatus.valueOf(statusStr.toUpperCase()) : null;
        Integer capacity = rs.getObject("capacity") != null ? rs.getInt("capacity") : null;
        LocalDateTime createdAt = rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null;
        LocalDateTime updatedAt = rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null;
        return new Event(id, name, type, description, startDate, endDate, location, status, capacity, createdAt, updatedAt);
    }
}

