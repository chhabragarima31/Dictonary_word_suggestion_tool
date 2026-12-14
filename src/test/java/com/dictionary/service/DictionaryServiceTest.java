package com.dictionary.service;

import com.dictionary.exception.DuplicateWordException;
import com.dictionary.exception.InvalidInputException;
import com.dictionary.exception.WordNotFoundException;
import com.dictionary.model.DictionaryEntry;
import com.dictionary.storage.InMemoryStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DictionaryServiceTest {
    private DictionaryService service;

    @BeforeEach
    void setUp() throws Exception {
        service = new DictionaryService(new InMemoryStore());
        service.addWord("Apple", "A fruit.");
        service.addWord("Apply", "To put to use.");
        service.addWord("Banana", "A yellow fruit.");
    }

    @Test
    void addWordIncreasesSize() throws Exception {
        service.addWord("Cherry", "A small red fruit.");
        assertEquals(4, service.size());
    }

    @Test
    void duplicateWordIsRejectedCaseInsensitively() {
        assertThrows(DuplicateWordException.class, () -> service.addWord("APPLE", "Another definition"));
    }

    @Test
    void blankWordOrDefinitionIsRejected() {
        assertThrows(InvalidInputException.class, () -> service.addWord("  ", "x"));
        assertThrows(InvalidInputException.class, () -> service.addWord("Word", " "));
        assertThrows(InvalidInputException.class, () -> service.addWord(null, "x"));
    }

    @Test
    void wordWithIllegalCharactersIsRejected() {
        assertThrows(InvalidInputException.class, () -> service.addWord("bad;word", "x"));
        assertThrows(InvalidInputException.class, () -> service.addWord("x".repeat(101), "x"));
    }

    @Test
    void searchIsCaseInsensitiveAndTrims() throws Exception {
        assertEquals("A fruit.", service.searchWord("  aPPle ").getDefinition());
    }

    @Test
    void searchUnknownWordThrows() {
        assertThrows(WordNotFoundException.class, () -> service.searchWord("Zebra"));
    }

    @Test
    void prefixSuggestionsAreSortedAndCaseInsensitive() {
        List<DictionaryEntry> r = service.getPrefixSuggestions("APP");
        assertEquals(List.of("Apple", "Apply"), r.stream().map(DictionaryEntry::getWord).toList());
        assertTrue(service.getPrefixSuggestions("").isEmpty());
        assertTrue(service.getPrefixSuggestions("zzz").isEmpty());
    }

    @Test
    void updateChangesDefinitionButKeepsWordSpelling() throws Exception {
        service.updateDefinition("apple", "Keeps the doctor away.");
        DictionaryEntry e = service.searchWord("Apple");
        assertEquals("Apple", e.getWord());
        assertEquals("Keeps the doctor away.", e.getDefinition());
        assertThrows(WordNotFoundException.class, () -> service.updateDefinition("nope", "x"));
    }

    @Test
    void removeDeletesWord() throws Exception {
        service.removeWord("banana");
        assertEquals(2, service.size());
        assertThrows(WordNotFoundException.class, () -> service.removeWord("banana"));
    }

    @Test
    void customOrderingWorks() {
        List<String> zToA = service.getAll(Comparator.<DictionaryEntry>naturalOrder().reversed())
                .stream().map(DictionaryEntry::getWord).toList();
        assertEquals(List.of("Banana", "Apply", "Apple"), zToA);
    }

    @Test
    void historyKeepsMostRecentFirstAndCountsSearches() throws Exception {
        service.searchWord("apple");
        service.searchWord("banana");
        service.searchWord("apple");
        assertEquals(List.of("Apple", "Banana"), service.getRecentSearches());
        var top = service.getMostSearched(1);
        assertEquals("Apple", top.get(0).getKey());
        assertEquals(2, top.get(0).getValue());
    }

    @Test
    void historyIsCappedAtTen() throws Exception {
        for (int i = 0; i < 15; i++) {
            service.addWord("Word" + i, "d");
            service.searchWord("Word" + i);
        }
        assertEquals(10, service.getRecentSearches().size());
    }

    @Test
    void concurrentAddsAreThreadSafe() throws Exception {
        Thread[] threads = new Thread[8];
        for (int t = 0; t < threads.length; t++) {
            final int id = t;
            threads[t] = new Thread(() -> {
                for (int i = 0; i < 50; i++) {
                    try {
                        service.addWord("T" + id + "x" + i, "d");
                    } catch (Exception e) {
                        fail(e);
                    }
                }
            });
            threads[t].start();
        }
        for (Thread t : threads) {
            t.join();
        }
        assertEquals(3 + 8 * 50, service.size());
    }
}
