package com.dictionary.exception;

/** Thrown when adding a word that already exists. */
public class DuplicateWordException extends DictionaryException {
    public DuplicateWordException(String word) {
        super("The word \"" + word + "\" already exists. Use 'Update' to change its definition.");
    }
}
