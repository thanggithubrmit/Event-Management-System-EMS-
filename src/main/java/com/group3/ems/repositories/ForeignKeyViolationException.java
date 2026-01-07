package com.group3.ems.repositories;

/**
 * @author group3
 */
public class ForeignKeyViolationException extends DataAccessException {

    private final String constraintName;

    public ForeignKeyViolationException(String message, String sqlState, String constraintName, Throwable cause) {
        super(message, sqlState, cause);
        this.constraintName = constraintName;
    }

    public String getConstraintName() {
        return constraintName;
    }
}


