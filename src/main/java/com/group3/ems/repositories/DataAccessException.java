package com.group3.ems.repositories;

/**
 * @author group3
 */
public class DataAccessException extends RuntimeException {

    private final String sqlState;

    public DataAccessException(String message, String sqlState, Throwable cause) {
        super(message, cause);
        this.sqlState = sqlState;
    }

    public String getSqlState() {
        return sqlState;
    }
}


