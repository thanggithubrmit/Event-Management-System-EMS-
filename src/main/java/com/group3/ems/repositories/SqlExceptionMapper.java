package com.group3.ems.repositories;

/**
 * @author group3
 */
import java.sql.SQLException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SqlExceptionMapper {

    private static final Pattern CONSTRAINT_PATTERN = Pattern.compile("constraint \"([^\"]+)\"", Pattern.CASE_INSENSITIVE);

    private SqlExceptionMapper() {
    }

    public static RuntimeException map(SQLException ex, String fallbackMessage) {
        String state = ex != null ? ex.getSQLState() : null;
        String constraint = extractConstraintName(ex);

        if ("23505".equals(state)) {
            return new UniqueConstraintViolationException(
                    fallbackMessage != null ? fallbackMessage : "Duplicate value",
                    state,
                    constraint,
                    ex
            );
        }
        if ("23503".equals(state)) {
            return new ForeignKeyViolationException(
                    fallbackMessage != null ? fallbackMessage : "Foreign key violation",
                    state,
                    constraint,
                    ex
            );
        }
        if ("23514".equals(state)) {
            return new CheckConstraintViolationException(
                    fallbackMessage != null ? fallbackMessage : "Invalid value",
                    state,
                    constraint,
                    ex
            );
        }
        return new DataAccessException(
                fallbackMessage != null ? fallbackMessage : "Database error",
                state,
                ex
        );
    }

    private static String extractConstraintName(SQLException ex) {
        if (ex == null || ex.getMessage() == null) {
            return null;
        }
        Matcher m = CONSTRAINT_PATTERN.matcher(ex.getMessage());
        if (m.find()) {
            return m.group(1);
        }
        return null;
    }
}


