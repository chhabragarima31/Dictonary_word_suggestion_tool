package com.dictionary.io;

import com.dictionary.model.DictionaryEntry;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Small RFC-4180 style CSV reader/writer.
 * Handles quoted fields, commas and escaped quotes inside fields, multi-line
 * quoted fields, CRLF line endings and a UTF-8 BOM (as written by Excel).
 */
public final class CsvUtil {
    private CsvUtil() {
    }

    public static List<String[]> read(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("File not found: " + path.toAbsolutePath());
        }
        return parse(Files.readString(path, StandardCharsets.UTF_8));
    }

    public static List<String[]> parse(String text) {
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        List<String[]> records = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    cur.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(cur.toString());
                cur.setLength(0);
            } else if (c == '\r' || c == '\n') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                endRecord(records, fields, cur);
            } else {
                cur.append(c);
            }
        }
        if (cur.length() > 0 || !fields.isEmpty()) {
            endRecord(records, fields, cur);
        }
        return records;
    }

    private static void endRecord(List<String[]> records, List<String> fields, StringBuilder cur) {
        fields.add(cur.toString());
        cur.setLength(0);
        boolean blankLine = fields.size() == 1 && fields.get(0).isBlank();
        if (!blankLine) {
            records.add(fields.toArray(new String[0]));
        }
        fields.clear();
    }

    public static void write(Path path, List<DictionaryEntry> entries) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (BufferedWriter w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            w.write("word,definition");
            w.newLine();
            for (DictionaryEntry e : entries) {
                w.write(quote(e.getWord()) + "," + quote(e.getDefinition()));
                w.newLine();
            }
        }
    }

    private static String quote(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
