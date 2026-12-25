package com.fiscalis.dao;

/** Unchecked wrapper for any database failure. Controllers turn it into DB_ERROR / SAVE_FAILED. */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
