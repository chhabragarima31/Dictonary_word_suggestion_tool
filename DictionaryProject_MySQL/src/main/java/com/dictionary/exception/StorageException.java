package com.dictionary.exception;

/** Wraps persistence failures (SQLException, file problems) so upper layers stay JDBC-free. */
public class StorageException extends DictionaryException {
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
