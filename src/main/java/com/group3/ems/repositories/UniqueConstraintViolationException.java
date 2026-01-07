package com.group3.ems.repositories;

/**
 * @author group3
 */
public class UniqueConstraintViolationException extends DataAccessException {

    private final String constraintName;

    public UniqueConstraintViolationException(String message, String sqlState, String constraintName, Throwable cause) {
        super(message, sqlState, cause);
        this.constraintName = constraintName;
    }

    public String getConstraintName() {
        return constraintName;
    }
}


