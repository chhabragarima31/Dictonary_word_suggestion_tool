package com.dictionary.service;

import com.dictionary.exception.DuplicateWordException;
import com.dictionary.exception.InvalidInputException;
import com.dictionary.exception.StorageException;
import com.dictionary.exception.WordNotFoundException;
import com.dictionary.io.CsvUtil;
import com.dictionary.model.DictionaryEntry;
import com.dictionary.storage.DictionaryStore;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.TreeMap;

/**
 * Business logic. Entries are cached in a TreeMap (sorted by lower-case word) and
 * written through to the {@link DictionaryStore}; the cache is only changed after the
 * store accepted the change, so memory and database never disagree.
 *
 * All public methods are synchronized because the background backup thread reads
 * this object while the console thread modifies it.
 */
public class DictionaryService {
    private static final int HISTORY_LIMIT = 10;

    private final DictionaryStore store;
    private final TreeMap<String, DictionaryEntry> entries = new TreeMap<>();
    private final Deque<String> recentSearches = new ArrayDeque<>();
    private final Map<String, Integer> searchCounts = new HashMap<>();

    public DictionaryService(DictionaryStore store) throws StorageException {
        this.store = store;
        for (DictionaryEntry e : store.findAll()) {
            entries.put(e.key(), e);
        }
    }

    public synchronized int size() {
        return entries.size();
    }

    public String storageDescription() {
        return store.describe();
    }

    // ---------------------------------------------------------------- CRUD

    public synchronized void addWord(String word, String definition)
            throws InvalidInputException, DuplicateWordException, StorageException {
        DictionaryEntry entry = new DictionaryEntry(Validator.word(word), Validator.definition(definition));
        if (entries.containsKey(entry.key())) {
            throw new DuplicateWordException(entry.getWord());
        }
        store.save(entry);
        entries.put(entry.key(), entry);
    }

    public synchronized DictionaryEntry updateDefinition(String word, String newDefinition)
            throws InvalidInputException, WordNotFoundException, StorageException {
        String w = Validator.word(word);
        DictionaryEntry old = entries.get(DictionaryEntry.keyOf(w));
        if (old == null) {
            throw new WordNotFoundException(w);
        }
        DictionaryEntry updated = new DictionaryEntry(old.getWord(), Validator.definition(newDefinition));
        store.save(updated);
        entries.put(updated.key(), updated);
        return updated;
    }

    public synchronized void removeWord(String word)
            throws InvalidInputException, WordNotFoundException, StorageException {
        String w = Validator.word(word);
        String key = DictionaryEntry.keyOf(w);
        if (!entries.containsKey(key)) {
            throw new WordNotFoundException(w);
        }
        store.deleteById(key);
        entries.remove(key);
    }

    /** Finds a word (case-insensitive) and records it in the search history. */
    public synchronized DictionaryEntry searchWord(String word)
            throws InvalidInputException, WordNotFoundException {
        String w = Validator.word(word);
        DictionaryEntry found = entries.get(DictionaryEntry.keyOf(w));
        if (found == null) {
            throw new WordNotFoundException(w);
        }
        recordSearch(found.getWord());
        return found;
    }

    // ---------------------------------------------------------------- queries

    /** Words starting with the prefix, A-Z. Uses TreeMap.subMap, i.e. O(log n + k), not a full scan. */
    public synchronized List<DictionaryEntry> getPrefixSuggestions(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return new ArrayList<>();
        }
        String p = DictionaryEntry.keyOf(prefix);
        return new ArrayList<>(entries.subMap(p, true, p + Character.MAX_VALUE, true).values());
    }

    /** All entries A-Z (natural order). */
    public synchronized List<DictionaryEntry> getAllSorted() {
        return new ArrayList<>(entries.values());
    }

    /** All entries in a caller-supplied order (Comparator). */
    public synchronized List<DictionaryEntry> getAll(Comparator<DictionaryEntry> order) {
        List<DictionaryEntry> list = new ArrayList<>(entries.values());
        list.sort(order);
        return list;
    }

    // ---------------------------------------------------------------- history

    private void recordSearch(String word) {
        recentSearches.remove(word);          // keep each word once, most recent first
        recentSearches.addFirst(word);
        while (recentSearches.size() > HISTORY_LIMIT) {
            recentSearches.removeLast();
        }
        searchCounts.merge(word, 1, Integer::sum);
    }

    public synchronized List<String> getRecentSearches() {
        return new ArrayList<>(recentSearches);
    }

    /** Top-n searched words using a PriorityQueue as a max-heap on the search count. */
    public synchronized List<Map.Entry<String, Integer>> getMostSearched(int n) {
        PriorityQueue<Map.Entry<String, Integer>> heap = new PriorityQueue<>((a, b) -> {
            int byCount = Integer.compare(b.getValue(), a.getValue());
            return byCount != 0 ? byCount : a.getKey().compareToIgnoreCase(b.getKey());
        });
        heap.addAll(searchCounts.entrySet());
        List<Map.Entry<String, Integer>> top = new ArrayList<>();
        while (!heap.isEmpty() && top.size() < n) {
            top.add(heap.poll());
        }
        return top;
    }

    // ---------------------------------------------------------------- CSV

    /** Imports rows; new words are added, existing words get their definition updated. Bad rows are skipped and reported. */
    public synchronized ImportResult importFromCsv(Path file) throws IOException, StorageException {
        List<String[]> rows = CsvUtil.read(file);
        Map<String, DictionaryEntry> valid = new LinkedHashMap<>();   // later rows win
        List<String> skipped = new ArrayList<>();

        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);
            int rowNo = i + 1;
            if (i == 0 && isHeader(row)) {
                continue;
            }
            if (row.length < 2) {
                skipped.add("Row " + rowNo + ": expected 2 columns (word,definition)");
                continue;
            }
            try {
                DictionaryEntry e = new DictionaryEntry(Validator.word(row[0]), Validator.definition(row[1]));
                valid.put(e.key(), e);
            } catch (InvalidInputException ex) {
                skipped.add("Row " + rowNo + ": " + ex.getMessage());
            }
        }

        store.saveAll(valid.values());       // one transaction for JDBC stores
        int added = 0;
        int updated = 0;
        for (DictionaryEntry e : valid.values()) {
            if (entries.put(e.key(), e) == null) {
                added++;
            } else {
                updated++;
            }
        }
        return new ImportResult(added, updated, skipped);
    }

    public void exportToCsv(Path file) throws IOException {
        CsvUtil.write(file, getAllSorted());
    }

    private static boolean isHeader(String[] row) {
        return row.length >= 2 && row[0].trim().equalsIgnoreCase("word")
                && row[1].trim().equalsIgnoreCase("definition");
    }

    /** Read-only snapshot, handy for reports. */
    public synchronized List<DictionaryEntry> snapshot() {
        return Collections.unmodifiableList(new ArrayList<>(entries.values()));
    }
}
