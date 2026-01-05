package com.group3.ems.repositories;

/**
 * @author group3
 */

import com.group3.ems.config.DatabaseConnection;
import com.group3.ems.models.Person;
import com.group3.ems.models.enums.Role;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Optional;

public class AuthRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuthRepository.class);

    private Connection getConnection() {
        Connection conn = DatabaseConnection.getInstance();
        if (conn == null) {
            throw new IllegalStateException("Database connection is not available");
        }
        return conn;
    }

    
    public Optional<Person> login(String username, String rawPassword) {
        String sql = """
                SELECT p.id,
                       p.full_name,
                       p.date_of_birth AS dob,
                       p.email,
                       p.phone,
                       p.username,
                       p.password_hash,
                       p.role,
                       COALESCE(a.person_id, pr.person_id, e.person_id, s.person_id) AS role_id
                FROM persons p
                LEFT JOIN attendees a ON p.id = a.person_id
                LEFT JOIN presenters pr ON p.id = pr.person_id
                LEFT JOIN event_admins e ON p.id = e.person_id
                LEFT JOIN system_admins s ON p.id = s.person_id
                WHERE p.username = ?
                """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                String storedHash = rs.getString("password_hash");
                if (!BCrypt.checkpw(rawPassword, storedHash)) {
                    return Optional.empty();
                }
                return Optional.of(mapPerson(rs, storedHash));
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to execute login for user {}", username, e);
            return Optional.empty();
        }
    }

   
    public Person registerAccount(String fullName,
                                  LocalDate dob,
                                  String email,
                                  String phone,
                                  String username,
                                  String rawPassword,
                                  String role) {
        String insertPerson = "INSERT INTO persons (full_name, date_of_birth, email, phone, username, password_hash, role) VALUES (?,?,?,?,?,?,?::user_role)";
        String hashed = BCrypt.hashpw(rawPassword, BCrypt.gensalt());
        String normalizedRole = normalizeRole(role);
        Connection conn = getConnection();
        try {
            conn.setAutoCommit(false);
            long personId;
            try (PreparedStatement ps = conn.prepareStatement(insertPerson, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, fullName);
                ps.setObject(2, dob);
                ps.setString(3, email);
                ps.setString(4, phone);
                ps.setString(5, username);
                ps.setString(6, hashed);
                ps.setString(7, normalizedRole);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Failed to retrieve generated person id");
                    }
                    personId = keys.getLong(1);
                }
            }

            insertRoleRow(conn, personId, normalizedRole);
            conn.commit();
            return new Person(personId, fullName, dob, email, phone, username, hashed, Role.valueOf(normalizedRole));
        } catch (Exception e) {
            try {
                conn.rollback();
            } catch (SQLException ex) {
                LOGGER.error("Failed to rollback after register failure", ex);
            }
            LOGGER.error("Failed to register account for username {}", username, e);
            throw new RuntimeException("Could not register account", e);
        } finally {
            try {
                conn.setAutoCommit(true);
            } catch (SQLException e) {
                LOGGER.warn("Failed to reset autocommit", e);
            }
        }
    }

   

    private void insertRoleRow(Connection conn, long personId, String role) throws SQLException {
        String normalized = normalizeRole(role);
        String tableName = switch (normalized) {
            case "ATTENDEE" -> "attendees";
            case "PRESENTER" -> "presenters";
            case "EVENT_ADMIN" -> "event_admins";
            case "SYSTEM_ADMIN" -> "system_admins";
            default -> throw new IllegalArgumentException("Unsupported role: " + role);
        };
        String sql = "INSERT INTO " + tableName + " (person_id) VALUES (?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, personId);
            ps.executeUpdate();
        }
    }

    private Person mapPerson(ResultSet rs, String passwordHash) throws SQLException {
        long id = rs.getLong("id");
        String fullName = rs.getString("full_name");
        LocalDate dob = rs.getObject("dob", LocalDate.class);
        String email = rs.getString("email");
        String phone = rs.getString("phone");
        String username = rs.getString("username");
        Role role = Role.valueOf(rs.getString("role").toUpperCase());
        return new Person(id, fullName, dob, email, phone, username, passwordHash, role);
    }

    private String normalizeRole(String role) {
        if (role == null) {
            throw new IllegalArgumentException("Role must not be null");
        }
        String normalized = role.trim().toUpperCase()
                .replace(' ', '_')
                .replace('-', '_');
        // validate against enum to fail fast with a clear message
        Role.valueOf(normalized);
        return normalized;
    }
}

