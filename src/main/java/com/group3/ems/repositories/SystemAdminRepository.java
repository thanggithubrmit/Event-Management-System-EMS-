package com.group3.ems.repositories;

/**
 * @author group3
 */

import com.group3.ems.models.SystemAdmin;
import com.group3.ems.models.Person;
import com.group3.ems.models.enums.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class SystemAdminRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(SystemAdminRepository.class);
    private final Connection connection;

    public SystemAdminRepository(Connection connection) {
        this.connection = connection;
    }

    public Optional<SystemAdmin> findById(long id) {
        String sql = """
                SELECT p.*
                FROM system_admins sa
                JOIN persons p ON p.id = sa.person_id
                WHERE sa.person_id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapSystemAdmin(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find system admin {}", id, e);
        }
        return Optional.empty();
    }

    public List<SystemAdmin> findAll() {
        String sql = """
                SELECT p.*
                FROM system_admins sa
                JOIN persons p ON p.id = sa.person_id
                ORDER BY p.id
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            java.util.ArrayList<SystemAdmin> results = new java.util.ArrayList<>();
            while (rs.next()) {
                results.add(mapSystemAdmin(rs));
            }
            return results;
        } catch (SQLException e) {
            LOGGER.error("Failed to list system admins", e);
            return List.of();
        }
    }

    public SystemAdmin save(SystemAdmin systemAdmin) {
        throw new UnsupportedOperationException("SystemAdmin save should be done via PersonRepository + linkRole");
    }

    public void delete(long id) {
        throw new UnsupportedOperationException("SystemAdmin delete should be done via PersonRepository (cascade)");
    }

    /**
     * System-admin-only person update.
     * <p>
     * Important: preserves {@code persons.password_hash} when the provided password hash is null/blank.
     * This prevents NOT NULL violations when the UI edit form intentionally omits password changes.
     * Also preserves role when {@code person.role} is null.
     */
    public Person updatePersonAsSystemAdmin(Person person) {
        if (person == null) {
            throw new IllegalArgumentException("person is required");
        }
        if (person.getId() <= 0) {
            throw new IllegalArgumentException("person.id is required");
        }
        if (person.getRole() == Role.VISITOR) {
            throw new IllegalArgumentException("Cannot set VISITOR role in DB");
        }

        String sql = """
                UPDATE persons
                   SET full_name = ?,
                       date_of_birth = ?,
                       email = ?,
                       phone = ?,
                       username = ?,
                       password_hash = COALESCE(NULLIF(BTRIM(?), ''), password_hash),
                       role = COALESCE(?::user_role, role)
                 WHERE id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, person.getFullName());
            LocalDate dob = person.getDob();
            ps.setObject(2, dob != null ? Date.valueOf(dob) : null);
            ps.setString(3, person.getEmail());
            ps.setString(4, person.getPhone());
            ps.setString(5, person.getUsername());
            ps.setString(6, person.getPasswordHash());
            ps.setString(7, person.getRole() != null ? person.getRole().name() : null);
            ps.setLong(8, person.getId());
            ps.executeUpdate();
            return person;
        } catch (SQLException e) {
            LOGGER.error("Failed to update person {} as system admin", person.getId(), e);
            throw SqlExceptionMapper.map(e, "Could not update person");
        }
    }

    private SystemAdmin mapSystemAdmin(ResultSet rs) throws SQLException {
        SystemAdmin sa = new SystemAdmin();
        sa.setId(rs.getLong("id"));
        sa.setFullName(rs.getString("full_name"));
        sa.setDob(rs.getDate("date_of_birth") != null ? rs.getDate("date_of_birth").toLocalDate() : null);
        sa.setEmail(rs.getString("email"));
        sa.setPhone(rs.getString("phone"));
        sa.setUsername(rs.getString("username"));
        sa.setPasswordHash(rs.getString("password_hash"));
        sa.setRole(Role.SYSTEM_ADMIN);
        sa.setCreatedAt(rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null);
        sa.setUpdatedAt(rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null);
        return sa;
    }
}

