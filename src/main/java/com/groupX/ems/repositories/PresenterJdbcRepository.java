package com.groupX.ems.repositories;

/**
 * @author 13
 */

import com.groupX.ems.models.Presenter;
import com.groupX.ems.models.enums.PresenterRole;
import com.groupX.ems.models.enums.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PresenterJdbcRepository implements PresenterRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(PresenterJdbcRepository.class);
    private final Connection connection;

    public PresenterJdbcRepository(Connection connection) {
        this.connection = connection;
    }

    @Override
    public Optional<Presenter> findById(long id) {
        String sql = """
                SELECT p.id,
                       p.full_name,
                       p.date_of_birth,
                       pr.bio,
                       pr.role AS presenter_role
                FROM presenters pr
                JOIN persons p ON p.id = pr.person_id
                WHERE p.id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapPresenter(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to find presenter {}", id, e);
        }
        return Optional.empty();
    }

    @Override
    public List<Presenter> findAll() {
        String sql = """
                SELECT p.id,
                       p.full_name,
                       p.date_of_birth,
                       pr.bio,
                       pr.role AS presenter_role
                FROM presenters pr
                JOIN persons p ON p.id = pr.person_id
                """;
        return queryPresenters(sql, ps -> {});
    }

    @Override
    public List<Presenter> findByEventId(long eventId) {
        String sql = """
                SELECT p.id,
                       p.full_name,
                       p.date_of_birth,
                       pr.bio,
                       pr.role AS presenter_role
                FROM presenters pr
                JOIN persons p ON p.id = pr.person_id
                JOIN session_presenters sp ON sp.presenter_id = pr.person_id
                JOIN sessions s ON s.id = sp.session_id
                WHERE s.event_id = ?
                """;
        return queryPresenters(sql, ps -> ps.setLong(1, eventId));
    }

    @Override
    public Presenter save(Presenter presenter) {
        throw new UnsupportedOperationException("Saving presenters is not supported in visitor mode");
    }

    @Override
    public void delete(long id) {
        throw new UnsupportedOperationException("Deleting presenters is not supported in visitor mode");
    }

    private List<Presenter> queryPresenters(String sql, ThrowingPreparedStatementConsumer binder) {
        List<Presenter> results = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.accept(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapPresenter(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Failed to query presenters", e);
        }
        return results;
    }

    private Presenter mapPresenter(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        String fullName = rs.getString("full_name");
        LocalDate dob = rs.getDate("date_of_birth") != null ? rs.getDate("date_of_birth").toLocalDate() : null;
        String bio = rs.getString("bio");
        String presenterRoleStr = rs.getString("presenter_role");
        PresenterRole presenterRole = presenterRoleStr != null
                ? PresenterRole.valueOf(presenterRoleStr.toUpperCase())
                : PresenterRole.OTHER;
        // Restricted info: do not expose phone/email/username/password
        Presenter p = new Presenter(id, fullName, dob, null, null,
                null, null, Role.PRESENTER, null, null, bio, presenterRole);
        return p;
    }

    @FunctionalInterface
    private interface ThrowingPreparedStatementConsumer {
        void accept(PreparedStatement ps) throws SQLException;
    }
}

