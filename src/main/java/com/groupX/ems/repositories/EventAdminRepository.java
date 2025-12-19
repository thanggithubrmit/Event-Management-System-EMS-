package com.groupX.ems.repositories;

/**
 * @author 13
 */

import com.groupX.ems.models.EventAdmin;
import com.groupX.ems.models.enums.Role;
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

public class EventAdminRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(EventAdminRepository.class);
    private final Connection connection;

    public EventAdminRepository(Connection connection) {
        this.connection = connection;
    }

    public Optional<EventAdmin> findById(long id) {
        String sql = """
                SELECT p.*
                FROM event_admins ea
                JOIN persons p ON p.id = ea.person_id
                WHERE ea.person_id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapEventAdmin(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find event admin {}", id, e);
        }
        return Optional.empty();
    }

    public List<EventAdmin> findAll() {
        String sql = """
                SELECT p.*
                FROM event_admins ea
                JOIN persons p ON p.id = ea.person_id
                ORDER BY p.id
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            java.util.ArrayList<EventAdmin> results = new java.util.ArrayList<>();
            while (rs.next()) {
                results.add(mapEventAdmin(rs));
            }
            return results;
        } catch (SQLException e) {
            LOGGER.error("Failed to list event admins", e);
            return List.of();
        }
    }

    public EventAdmin save(EventAdmin eventAdmin) {
        throw new UnsupportedOperationException("EventAdmin save should be done via PersonRepository + linkRole");
    }

    public void delete(long id) {
        throw new UnsupportedOperationException("EventAdmin delete should be done via PersonRepository (cascade)");
    }

    private EventAdmin mapEventAdmin(ResultSet rs) throws SQLException {
        EventAdmin ea = new EventAdmin();
        ea.setId(rs.getLong("id"));
        ea.setFullName(rs.getString("full_name"));
        ea.setDob(rs.getDate("date_of_birth") != null ? rs.getDate("date_of_birth").toLocalDate() : null);
        ea.setEmail(rs.getString("email"));
        ea.setPhone(rs.getString("phone"));
        ea.setUsername(rs.getString("username"));
        ea.setPasswordHash(rs.getString("password_hash"));
        ea.setRole(Role.EVENT_ADMIN);
        ea.setCreatedAt(rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null);
        ea.setUpdatedAt(rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null);
        return ea;
    }
}

