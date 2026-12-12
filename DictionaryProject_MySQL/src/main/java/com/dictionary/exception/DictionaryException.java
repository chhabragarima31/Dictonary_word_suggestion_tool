package com.dictionary.exception;

/** Base checked exception for every expected failure in the application. */
public class DictionaryException extends Exception {
    public DictionaryException(String message) {
        super(message);
    }

    public DictionaryException(String message, Throwable cause) {
        super(message, cause);
    }
}
