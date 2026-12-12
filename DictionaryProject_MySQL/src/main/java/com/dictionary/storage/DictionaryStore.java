package com.dictionary.storage;

import com.dictionary.exception.StorageException;
import com.dictionary.model.DictionaryEntry;

/** Storage back-end for dictionary entries. Keys are {@link DictionaryEntry#key()} values. */
public interface DictionaryStore extends Repository<String, DictionaryEntry> {

    /** Human readable name, e.g. "MySQL (jdbc:mysql://localhost:3306/dictionary_db)". */
    String describe();

    /** Prepares the back-end (e.g. creates the table). Called once at start-up. */
    default void initialize() throws StorageException {
    }
}
