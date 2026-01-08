package com.group3.ems.repositories;

/**
 * @author group3
 */

import com.group3.ems.config.DatabaseConnection;
import com.group3.ems.models.Person;
import com.group3.ems.models.enums.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PersonRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(PersonRepository.class);

    private Connection getConnection() {
        Connection conn = DatabaseConnection.getInstance();
        if (conn == null) {
            throw new IllegalStateException("Database connection is not available");
        }
        return conn;
    }

    public Optional<Person> findById(long id) {
        String sql = """
                SELECT id, full_name, date_of_birth, email, phone, username, password_hash, role
                FROM persons
                WHERE id = ?
                """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapPerson(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find person by id {}", id, e);
        }
        return Optional.empty();
    }

    public Optional<Person> findByUsername(String username) {
        String sql = """
                SELECT id, full_name, date_of_birth, email, phone, username, password_hash, role
                FROM persons
                WHERE username = ?
                """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapPerson(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find person by username {}", username, e);
        }
        return Optional.empty();
    }

    public List<Person> findAll() {
        String sql = """
                SELECT id, full_name, date_of_birth, email, phone, username, password_hash, role
                FROM persons
                ORDER BY id
                """;
        List<Person> results = new ArrayList<>();
        try (PreparedStatement ps = getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                results.add(mapPerson(rs));
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to load all persons", e);
        }
        return results;
    }

    public List<Person> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        // Use ANY(?) for efficient batching in PostgreSQL
        String sql = """
                SELECT id, full_name, date_of_birth, email, phone, username, password_hash, role
                FROM persons
                WHERE id = ANY (?)
                """;
        List<Person> results = new ArrayList<>();
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            java.sql.Array arr = getConnection().createArrayOf("bigint", ids.toArray());
            ps.setArray(1, arr);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapPerson(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to load persons by ids {}", ids, e);
        }
        return results;
    }

    /**
     * Search persons by keyword in full_name / username / email (case-insensitive).
     * Used by audit log filters to resolve actor keyword -> person ids.
     */
    public List<Long> searchPersonIdsByKeyword(String keyword, int limit) {
        String q = keyword != null ? keyword.trim() : "";
        if (q.isBlank()) {
            return List.of();
        }
        int lim = limit > 0 ? limit : 50;
        String pattern = "%" + q.toLowerCase() + "%";
        String sql = """
                SELECT id
                FROM persons
                WHERE LOWER(COALESCE(full_name,'')) LIKE ?
                   OR LOWER(COALESCE(username,'')) LIKE ?
                   OR LOWER(COALESCE(email,'')) LIKE ?
                ORDER BY id ASC
                LIMIT ?
                """;
        List<Long> ids = new ArrayList<>();
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            ps.setInt(4, lim);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getLong("id"));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to search person ids by keyword {}", keyword, e);
        }
        return ids;
    }

    public List<Person> findAllByRole(Role role) {
        if (role == null || role == Role.VISITOR) {
            return List.of();
        }
        String sql = """
                SELECT id, full_name, date_of_birth, email, phone, username, password_hash, role
                FROM persons
                WHERE role = ?::user_role
                ORDER BY id
                """;
        List<Person> results = new ArrayList<>();
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, role.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapPerson(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to load persons by role {}", role, e);
        }
        return results;
    }

    public Map<Role, Long> countByRoleExcludingVisitor() {
        String sql = """
                SELECT role, COUNT(*) AS cnt
                FROM persons
                WHERE role IS NOT NULL AND role != 'VISITOR'::user_role
                GROUP BY role
                """;
        Map<Role, Long> result = new java.util.EnumMap<>(Role.class);
        try (PreparedStatement ps = getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String roleStr = rs.getString("role");
                long cnt = rs.getLong("cnt");
                if (roleStr != null) {
                    try {
                        Role role = Role.valueOf(roleStr.toUpperCase());
                        result.put(role, cnt);
                    } catch (IllegalArgumentException e) {
                        LOGGER.warn("Unknown role in database: {}", roleStr);
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to count persons by role", e);
        }
        return result;
    }

    public record TopAttendeeRow(long personId, String fullName, String username, String email, long ticketCount) {
    }

    /**
     * Top attendees by number of tickets (ACTIVE/USED) created within optional date range.
     * Uses ticket_qr_codes.created_at as the ticket creation timestamp.
     */
    public List<TopAttendeeRow> findTopAttendeesByTicketCount(LocalDate from, LocalDate to, int limit) {
        String sql = """
                SELECT p.id AS person_id,
                       p.full_name AS full_name,
                       p.username AS username,
                       p.email AS email,
                       COUNT(t.id) AS ticket_count
                FROM persons p
                JOIN tickets t ON t.attendee_id = p.id
                JOIN ticket_qr_codes q ON q.ticket_id = t.id
                WHERE p.role = 'ATTENDEE'::user_role
                  AND t.status IN ('ACTIVE'::ticket_status,'USED'::ticket_status)
                  AND (?::date IS NULL OR DATE(q.created_at) >= ?::date)
                  AND (?::date IS NULL OR DATE(q.created_at) <= ?::date)
                GROUP BY p.id, p.full_name, p.username, p.email
                ORDER BY ticket_count DESC, p.id ASC
                LIMIT ?
                """;
        java.sql.Date fromDate = from != null ? java.sql.Date.valueOf(from) : null;
        java.sql.Date toDate = to != null ? java.sql.Date.valueOf(to) : null;
        int lim = limit > 0 ? limit : 10;
        List<TopAttendeeRow> out = new ArrayList<>();
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            int i = 1;
            ps.setDate(i++, fromDate);
            ps.setDate(i++, fromDate);
            ps.setDate(i++, toDate);
            ps.setDate(i++, toDate);
            ps.setInt(i, lim);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new TopAttendeeRow(
                            rs.getLong("person_id"),
                            rs.getString("full_name"),
                            rs.getString("username"),
                            rs.getString("email"),
                            rs.getLong("ticket_count")
                    ));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to load top attendees from={} to={}", from, to, e);
            return List.of();
        }
        return out;
    }

    // Backward-compat naming for prompt.txt
    public Person createPerson(Person person) {
        return insert(person);
    }

    public Person updatePerson(Person person) {
        return update(person);
    }

    public void deletePerson(long personId) {
        delete(personId);
    }

    /**
     * Link the person into role-specific table (attendees/presenters/event_admins/system_admins).
     * Uses ON CONFLICT DO NOTHING to keep idempotent.
     */
    public void linkRole(long personId, Role role) {
        if (role == null || role == Role.VISITOR) {
            throw new IllegalArgumentException("Cannot link VISITOR role to DB role tables");
        }
        String sql = switch (role) {
            case ATTENDEE -> "INSERT INTO attendees (person_id) VALUES (?) ON CONFLICT DO NOTHING";
            case PRESENTER -> "INSERT INTO presenters (person_id) VALUES (?) ON CONFLICT DO NOTHING";
            case EVENT_ADMIN -> "INSERT INTO event_admins (person_id) VALUES (?) ON CONFLICT DO NOTHING";
            case SYSTEM_ADMIN -> "INSERT INTO system_admins (person_id) VALUES (?) ON CONFLICT DO NOTHING";
            default -> throw new IllegalArgumentException("Unsupported role: " + role);
        };
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setLong(1, personId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to link role {} for person {}", role, personId, e);
            throw new RuntimeException("Could not link role", e);
        }
    }

    public Person save(Person person) {
        if (person.getId() == 0) {
            return insert(person);
        }
        return update(person);
    }

    public void delete(long id) {
        String sql = "DELETE FROM persons WHERE id = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to delete person {}", id, e);
        }
    }

    private Person insert(Person person) {
        String sql = """
                INSERT INTO persons (full_name, date_of_birth, email, phone, username, password_hash, role)
                VALUES (?,?,?,?,?,?,?::user_role)
                """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindPerson(ps, person);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    person.setId(keys.getLong(1));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to insert person {}", person.getUsername(), e);
            throw SqlExceptionMapper.map(e, "Could not insert person");
        }
        return person;
    }

    private Person update(Person person) {
        // If password_hash is not provided (null or empty), preserve the existing one
        String existingPasswordHash = null;
        if (person.getPasswordHash() == null || person.getPasswordHash().isBlank()) {
            Optional<Person> existing = findById(person.getId());
            if (existing.isPresent()) {
                existingPasswordHash = existing.get().getPasswordHash();
                person.setPasswordHash(existingPasswordHash);
            }
        }
        
        String sql = """
                UPDATE persons
                   SET full_name = ?,
                       date_of_birth = ?,
                       email = ?,
                       phone = ?,
                       username = ?,
                       password_hash = ?,
                       role = ?::user_role
                 WHERE id = ?
                """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            bindPerson(ps, person);
            ps.setLong(8, person.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to update person {}", person.getId(), e);
            throw SqlExceptionMapper.map(e, "Could not update person");
        }
        return person;
    }

    private void bindPerson(PreparedStatement ps, Person person) throws SQLException {
        ps.setString(1, person.getFullName());
        LocalDate dob = person.getDob();
        ps.setObject(2, dob != null ? Date.valueOf(dob) : null);
        ps.setString(3, person.getEmail());
        ps.setString(4, person.getPhone());
        ps.setString(5, person.getUsername());
        ps.setString(6, person.getPasswordHash());
        Role role = person.getRole() != null ? person.getRole() : Role.ATTENDEE;
        ps.setString(7, role.name());
    }

    private Person mapPerson(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        String fullName = rs.getString("full_name");
        LocalDate dob = rs.getDate("date_of_birth") != null ? rs.getDate("date_of_birth").toLocalDate() : null;
        String email = rs.getString("email");
        String phone = rs.getString("phone");
        String username = rs.getString("username");
        String passwordHash = rs.getString("password_hash");
        Role role = Role.valueOf(rs.getString("role").toUpperCase());
        return new Person(id, fullName, dob, email, phone, username, passwordHash, role);
    }
}

