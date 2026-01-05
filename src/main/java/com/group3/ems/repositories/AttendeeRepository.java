package com.group3.ems.repositories;

/**
 * @author group3
 */

import com.group3.ems.models.Attendee;
import com.group3.ems.models.Event;
import com.group3.ems.models.Session;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.EventType;
import com.group3.ems.models.enums.Role;
import com.group3.ems.models.enums.SessionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class AttendeeRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(AttendeeRepository.class);
    private final Connection connection;

    public AttendeeRepository(Connection connection) {
        this.connection = connection;
    }

    public Optional<Attendee> findByPersonId(long personId) {
        String sql = """
                SELECT p.*
                FROM attendees a
                JOIN persons p ON p.id = a.person_id
                WHERE a.person_id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, personId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapAttendee(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find attendee {}", personId, e);
        }
        return Optional.empty();
    }

    public void registerForSession(long attendeeId, long sessionId) {
        String sql = "INSERT INTO schedules (attendee_id, session_id) VALUES (?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, attendeeId);
            ps.setLong(2, sessionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to register attendee {} for session {}", attendeeId, sessionId, e);
            throw new RuntimeException("Could not register for session", e);
        }
    }

    public void cancelRegistration(long attendeeId, long sessionId) {
        String sql = "DELETE FROM schedules WHERE attendee_id = ? AND session_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, attendeeId);
            ps.setLong(2, sessionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to cancel registration attendee {} for session {}", attendeeId, sessionId, e);
            throw new RuntimeException("Could not cancel registration", e);
        }
    }

    public List<Session> findRegisteredSessions(long attendeeId) {
        String sql = """
                SELECT s.*
                FROM schedules sch
                JOIN sessions s ON s.id = sch.session_id
                WHERE sch.attendee_id = ?
                ORDER BY s.start_time ASC
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, attendeeId);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.ArrayList<Session> results = new java.util.ArrayList<>();
                while (rs.next()) {
                    results.add(mapSession(rs));
                }
                return results;
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find sessions for attendee {}", attendeeId, e);
            return List.of();
        }
    }

    public List<Event> findEventHistory(long attendeeId) {
        String sql = """
                SELECT DISTINCT e.*
                FROM schedules sch
                JOIN sessions s ON s.id = sch.session_id
                JOIN events e ON e.id = s.event_id
                WHERE sch.attendee_id = ?
                ORDER BY e.start_date DESC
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
            LOGGER.error("Failed to find event history for attendee {}", attendeeId, e);
            return List.of();
        }
    }

    // Backward-compat skeleton methods
    public Optional<Attendee> findById(long id) {
        return findByPersonId(id);
    }

    public List<Attendee> findAll() {
        String sql = """
                SELECT p.*
                FROM attendees a
                JOIN persons p ON p.id = a.person_id
                ORDER BY p.id ASC
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            java.util.ArrayList<Attendee> results = new java.util.ArrayList<>();
            while (rs.next()) {
                results.add(mapAttendee(rs));
            }
            return results;
        } catch (SQLException e) {
            LOGGER.error("Failed to load attendees", e);
            return List.of();
        }
    }

    public Attendee save(Attendee attendee) {
        throw new UnsupportedOperationException("Saving attendees should be done via PersonRepository + role table");
    }

    public void delete(long id) {
        throw new UnsupportedOperationException("Deleting attendees should be done via PersonRepository (cascade)");
    }

    private Attendee mapAttendee(ResultSet rs) throws SQLException {
        Attendee a = new Attendee();
        a.setId(rs.getLong("id"));
        a.setFullName(rs.getString("full_name"));
        a.setDob(rs.getDate("date_of_birth") != null ? rs.getDate("date_of_birth").toLocalDate() : null);
        a.setEmail(rs.getString("email"));
        a.setPhone(rs.getString("phone"));
        a.setUsername(rs.getString("username"));
        a.setPasswordHash(rs.getString("password_hash"));
        String roleStr = rs.getString("role");
        a.setRole(roleStr != null ? Role.valueOf(roleStr.toUpperCase()) : Role.ATTENDEE);
        a.setCreatedAt(rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null);
        a.setUpdatedAt(rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null);
        return a;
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

