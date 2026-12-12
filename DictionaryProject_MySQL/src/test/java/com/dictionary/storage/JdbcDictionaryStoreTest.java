package com.dictionary.storage;

import com.dictionary.config.AppConfig;
import com.dictionary.exception.StorageException;
import com.dictionary.model.DictionaryEntry;
import com.dictionary.service.DictionaryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Integration tests against a real MySQL server, using a SEPARATE database called
 * "dictionary_test" (your real data in dictionary_db is never touched).
 * User and password are taken from config/db.properties.
 * If MySQL is not reachable the tests are SKIPPED (not failed).
 */
class JdbcDictionaryStoreTest {
    private static final String TEST_URL = "jdbc:mysql://localhost:3306/dictionary_test"
            + "?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true";

    private final AppConfig config = AppConfig.load(Path.of("config", "db.properties"));
    private JdbcDictionaryStore store;

    private JdbcDictionaryStore newStore() {
        return new JdbcDictionaryStore(TEST_URL, config.get("mysql.user", "root"),
                config.get("mysql.password", ""), "MySQL test");
    }

    @BeforeEach
    void setUp() throws Exception {
        store = newStore();
        try {
            store.initialize();
        } catch (StorageException e) {
            assumeTrue(false, "MySQL not reachable - skipping: " + e.getMessage());
        }
        try (Connection c = DriverManager.getConnection(TEST_URL, config.get("mysql.user", "root"),
                config.get("mysql.password", ""));
             Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM words");      // start every test with an empty table
        }
    }

    @Test
    void saveFindUpdateDelete() throws Exception {
        store.save(new DictionaryEntry("Java", "A language"));
        assertEquals("A language", store.findById("java").orElseThrow().getDefinition());

        store.save(new DictionaryEntry("Java", "Updated"));
        assertEquals(1, store.findAll().size());
        assertEquals("Updated", store.findById("java").orElseThrow().getDefinition());

        assertTrue(store.deleteById("java"));
        assertFalse(store.deleteById("java"));
        assertTrue(store.findById("java").isEmpty());
    }

    @Test
    void saveAllStoresEverything() throws Exception {
        store.saveAll(List.of(new DictionaryEntry("A", "1"), new DictionaryEntry("B", "2")));
        assertEquals(2, store.findAll().size());
    }

    @Test
    void sqlInjectionAttemptIsStoredAsPlainText() throws Exception {
        String nasty = "x'); DROP TABLE words; --";
        store.save(new DictionaryEntry("Safe", nasty));
        assertEquals(nasty, store.findById("safe").orElseThrow().getDefinition());
    }

    @Test
    void unicodeTextIsStoredCorrectly() throws Exception {
        store.save(new DictionaryEntry("Café", "Un lieu où l'on boit du café – ☕ 咖啡"));
        assertEquals("Un lieu où l'on boit du café – ☕ 咖啡", store.findById("café").orElseThrow().getDefinition());
    }

    @Test
    void dataSurvivesRestart() throws Exception {
        DictionaryService first = new DictionaryService(store);
        first.addWord("Persist", "Still here after restart");

        JdbcDictionaryStore reopened = newStore();
        reopened.initialize();
        DictionaryService second = new DictionaryService(reopened);
        assertEquals("Still here after restart", second.searchWord("persist").getDefinition());
    }

    @Test
    void unreachableDatabaseGivesStorageException() {
        JdbcDictionaryStore bad = new JdbcDictionaryStore(
                "jdbc:mysql://localhost:1/none?useSSL=false", "nobody", "wrong", "bad");
        assertThrows(StorageException.class, bad::initialize);
    }
}
