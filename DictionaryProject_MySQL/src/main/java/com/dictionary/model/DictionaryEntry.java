package com.dictionary.model;

import java.util.Locale;
import java.util.Objects;

/**
 * Immutable word + definition pair. Natural ordering is case-insensitive A-Z
 * (Comparable), which is what the TreeMap in the service layer relies on.
 */
public final class DictionaryEntry implements Comparable<DictionaryEntry> {
    private final String word;
    private final String definition;

    public DictionaryEntry(String word, String definition) {
        this.word = Objects.requireNonNull(word, "word").trim();
        this.definition = Objects.requireNonNull(definition, "definition").trim();
    }

    /** Normalised lookup key: trimmed + lower-case. */
    public static String keyOf(String word) {
        return word.trim().toLowerCase(Locale.ROOT);
    }

    public String key() {
        return keyOf(word);
    }

    public String getWord() {
        return word;
    }

    public String getDefinition() {
        return definition;
    }

    @Override
    public int compareTo(DictionaryEntry other) {
        return key().compareTo(other.key());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DictionaryEntry other)) return false;
        return key().equals(other.key());
    }

    @Override
    public int hashCode() {
        return key().hashCode();
    }

    @Override
    public String toString() {
        return word + " : " + definition;
    }
}
