package com.dictionary.storage;

import com.dictionary.exception.StorageException;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Generic repository contract (K = key type, T = stored type).
 */
public interface Repository<K, T> {

    List<T> findAll() throws StorageException;

    Optional<T> findById(K id) throws StorageException;

    /** Inserts the item, or updates it if its key already exists. */
    void save(T item) throws StorageException;

    /** @return true if something was deleted */
    boolean deleteById(K id) throws StorageException;

    /** Saves many items. Implementations may override this to do it atomically. */
    default void saveAll(Collection<? extends T> items) throws StorageException {
        for (T item : items) {
            save(item);
        }
    }
}
