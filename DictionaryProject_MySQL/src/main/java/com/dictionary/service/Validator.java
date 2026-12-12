package com.dictionary.service;

import com.dictionary.exception.InvalidInputException;

import java.util.regex.Pattern;

/** Central input validation. Returns the trimmed value or throws InvalidInputException. */
public final class Validator {
    public static final int MAX_WORD_LENGTH = 100;
    public static final int MAX_DEFINITION_LENGTH = 1000;

    // letters (any language), digits, spaces, apostrophes and hyphens; must start with a letter/digit
    private static final Pattern WORD_PATTERN = Pattern.compile("[\\p{L}0-9][\\p{L}0-9 '\\-]*");

    private Validator() {
    }

    public static String word(String word) throws InvalidInputException {
        if (word == null || word.isBlank()) {
            throw new InvalidInputException("Word cannot be empty.");
        }
        String w = word.trim();
        if (w.length() > MAX_WORD_LENGTH) {
            throw new InvalidInputException("Word is too long (max " + MAX_WORD_LENGTH + " characters).");
        }
        if (!WORD_PATTERN.matcher(w).matches()) {
            throw new InvalidInputException(
                    "Word may only contain letters, digits, spaces, apostrophes and hyphens: \"" + w + "\"");
        }
        return w;
    }

    public static String definition(String definition) throws InvalidInputException {
        if (definition == null || definition.isBlank()) {
            throw new InvalidInputException("Definition cannot be empty.");
        }
        String d = definition.trim();
        if (d.length() > MAX_DEFINITION_LENGTH) {
            throw new InvalidInputException("Definition is too long (max " + MAX_DEFINITION_LENGTH + " characters).");
        }
        return d;
    }
}
