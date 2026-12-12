package com.dictionary.exception;

/** Thrown when a word does not exist in the dictionary. */
public class WordNotFoundException extends DictionaryException {
    public WordNotFoundException(String word) {
        super("The word \"" + word + "\" was not found.");
    }
}
