package com.dictionary.storage;

import com.dictionary.model.DictionaryEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Non-persistent store: used as a fallback when the database is unreachable, and in unit tests. */
public class InMemoryStore implements DictionaryStore {
    private final Map<String, DictionaryEntry> data = new ConcurrentHashMap<>();

    @Override
    public String describe() {
        return "In-memory (data is lost on exit)";
    }

    @Override
    public List<DictionaryEntry> findAll() {
        return new ArrayList<>(data.values());
    }

    @Override
    public Optional<DictionaryEntry> findById(String key) {
        return Optional.ofNullable(data.get(key));
    }

    @Override
    public void save(DictionaryEntry entry) {
        data.put(entry.key(), entry);
    }

    @Override
    public boolean deleteById(String key) {
        return data.remove(key) != null;
    }
}
