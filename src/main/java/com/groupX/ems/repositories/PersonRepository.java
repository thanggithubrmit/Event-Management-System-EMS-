package com.groupX.ems.repositories;

import com.groupX.ems.config.DatabaseConnection;
import com.groupX.ems.models.Person;
import com.groupX.ems.models.enums.Role;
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
import java.util.Optional;

/**
 * JDBC-backed repository for the "persons" table (CRUD, load user details, list users).
 */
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
            throw new RuntimeException("Could not insert person", e);
        }
        return person;
    }

    private Person update(Person person) {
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
            throw new RuntimeException("Could not update person", e);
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
        Role role = person.getRole() != null ? person.getRole() : Role.ANONYMOUS;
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

