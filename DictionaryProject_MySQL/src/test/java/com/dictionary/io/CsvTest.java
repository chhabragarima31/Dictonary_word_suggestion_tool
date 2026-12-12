package com.dictionary.io;

import com.dictionary.exception.StorageException;
import com.dictionary.model.DictionaryEntry;
import com.dictionary.service.DictionaryService;
import com.dictionary.service.ImportResult;
import com.dictionary.storage.InMemoryStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvTest {
    @TempDir
    Path dir;

    @Test
    void parsesQuotedCommasEscapedQuotesAndMultilineFields() {
        String csv = "word,definition\n\"Java\",\"High-level, object-oriented\"\n\"Q\",\"He said \"\"hi\"\"\"\n\"Multi\",\"line1\nline2\"\n";
        List<String[]> rows = CsvUtil.parse(csv);
        assertEquals(4, rows.size());
        assertEquals("High-level, object-oriented", rows.get(1)[1]);
        assertEquals("He said \"hi\"", rows.get(2)[1]);
        assertEquals("line1\nline2", rows.get(3)[1]);
    }

    @Test
    void handlesBomCrlfAndBlankLines() {
        List<String[]> rows = CsvUtil.parse("\uFEFFword,definition\r\n\r\nA,b\r\n");
        assertEquals(2, rows.size());
        assertEquals("word", rows.get(0)[0]);
    }

    @Test
    void roundTripExportThenImport() throws Exception {
        DictionaryService a = new DictionaryService(new InMemoryStore());
        a.addWord("Comma", "has, a comma");
        a.addWord("Quote", "says \"hello\"");
        Path file = dir.resolve("out.csv");
        a.exportToCsv(file);

        DictionaryService b = new DictionaryService(new InMemoryStore());
        ImportResult r = b.importFromCsv(file);
        assertEquals(2, r.added());
        assertEquals("says \"hello\"", b.searchWord("quote").getDefinition());
    }

    @Test
    void importReportsSkippedRowsAndUpdatesExisting() throws Exception {
        DictionaryService s = new DictionaryService(new InMemoryStore());
        s.addWord("Java", "old");
        Path file = dir.resolve("in.csv");
        Files.writeString(file,
                "\uFEFFword,definition\nJava,new definition\nGood,fine\nbad;word,x\nonlyone\n,empty word\n",
                StandardCharsets.UTF_8);
        ImportResult r = s.importFromCsv(file);
        assertEquals(1, r.added());
        assertEquals(1, r.updated());
        assertEquals(3, r.skipped().size());
        assertEquals("new definition", s.searchWord("java").getDefinition());
    }

    @Test
    void importMissingFileThrowsIOException() throws StorageException {
        DictionaryService s = new DictionaryService(new InMemoryStore());
        assertThrows(IOException.class, () -> s.importFromCsv(dir.resolve("missing.csv")));
    }

    @Test
    void entryEqualityIsCaseInsensitive() {
        assertEquals(new DictionaryEntry("Java", "a"), new DictionaryEntry("JAVA", "b"));
    }
}
