package com.group3.ems.repositories;

/**
 * @author group3
 */
public class CheckConstraintViolationException extends DataAccessException {

    private final String constraintName;

    public CheckConstraintViolationException(String message, String sqlState, String constraintName, Throwable cause) {
        super(message, sqlState, cause);
        this.constraintName = constraintName;
    }

    public String getConstraintName() {
        return constraintName;
    }
}


