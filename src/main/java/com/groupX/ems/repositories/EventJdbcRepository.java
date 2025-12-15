package com.groupX.ems.repositories;

/**
 * @author 13
 */

import com.groupX.ems.models.Event;
import com.groupX.ems.models.enums.EventStatus;
import com.groupX.ems.models.enums.EventType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EventJdbcRepository implements EventRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(EventJdbcRepository.class);
    private final Connection connection;

    public EventJdbcRepository(Connection connection) {
        this.connection = connection;
    }

    @Override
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

    @Override
    public List<Event> findAll() {
        return findPublicEvents(null, null, null, null, false);
    }

    @Override
    public List<Event> findPublicEvents(String eventType,
                                        LocalDate startDate,
                                        LocalDate endDate,
                                        String location,
                                        boolean onlyAvailable) {
        StringBuilder sql = new StringBuilder("""
                SELECT e.*,
                       COALESCE(SUM(s.capacity), 0) AS total_capacity,
                       COALESCE(SUM(booked.booked_count), 0) AS booked_count
                FROM events e
                LEFT JOIN sessions s ON s.event_id = e.id
                LEFT JOIN (
                    SELECT session_id, COUNT(*) AS booked_count
                    FROM tickets
                    WHERE status IN ('ACTIVE','USED')
                    GROUP BY session_id
                ) booked ON booked.session_id = s.id
                WHERE 1=1
                """);

        List<Object> params = new ArrayList<>();
        if (eventType != null && !eventType.isBlank() && !"All types".equalsIgnoreCase(eventType)) {
            sql.append(" AND e.type = ?::event_type");
            params.add(eventType.trim().toUpperCase());
        }
        if (startDate != null) {
            sql.append(" AND e.end_date >= ?");
            params.add(Date.valueOf(startDate));
        }
        if (endDate != null) {
            sql.append(" AND e.start_date <= ?");
            params.add(Date.valueOf(endDate));
        }
        if (location != null && !location.isBlank()) {
            sql.append(" AND LOWER(e.location) LIKE ?");
            params.add("%" + location.toLowerCase() + "%");
        }

        sql.append(" GROUP BY e.id");
        if (onlyAvailable) {
            sql.append(" HAVING (COALESCE(SUM(s.capacity),0) - COALESCE(SUM(booked.booked_count),0)) > 0");
            sql.append(" OR COALESCE(SUM(s.capacity),0) = 0");
        }

        List<Event> results = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapEvent(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to query public events", e);
        }
        return results;
    }

    @Override
    public Event save(Event event) {
        throw new UnsupportedOperationException("Save not implemented for EventJdbcRepository");
    }

    @Override
    public void delete(long id) {
        throw new UnsupportedOperationException("Delete not implemented for EventJdbcRepository");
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
        byte[] imageData = rs.getBytes("image_data");
        LocalDateTime createdAt = rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null;
        LocalDateTime updatedAt = rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null;
        return new Event(id, name, type, description, startDate, endDate, location, status, capacity, imageData, createdAt, updatedAt);
    }
}

