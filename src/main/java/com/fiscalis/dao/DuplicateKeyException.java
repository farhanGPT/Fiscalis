package com.fiscalis.dao;

/** A UNIQUE constraint was violated (e.g. a generated NTN or PSID already exists). */
public class DuplicateKeyException extends DataAccessException {

    public DuplicateKeyException(String message, Throwable cause) {
        super(message, cause);
    }
}
