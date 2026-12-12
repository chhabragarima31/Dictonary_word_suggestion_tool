package com.dictionary.exception;

/** Thrown when user supplied data fails validation. */
public class InvalidInputException extends DictionaryException {
    public InvalidInputException(String message) {
        super(message);
    }
}
