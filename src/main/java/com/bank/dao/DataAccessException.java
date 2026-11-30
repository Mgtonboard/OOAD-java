package com.bank.dao;

/** Unchecked wrapper for SQLException so the layers above don't need try/catch for SQL. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
