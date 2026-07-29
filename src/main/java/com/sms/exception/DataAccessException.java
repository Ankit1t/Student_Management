package com.sms.exception;

/**
 * Unchecked wrapper for persistence failures. Keeps checked {@link java.sql.SQLException}
 * from leaking out of the DAO layer into services and UI, while preserving the
 * original cause for logging.
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
