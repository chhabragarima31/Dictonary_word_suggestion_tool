package com.dictionary.config;

import com.dictionary.storage.DictionaryStore;
import com.dictionary.storage.JdbcDictionaryStore;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Reads config/db.properties and builds the MySQL-backed store. */
public class AppConfig {
    public static final Path DEFAULT_FILE = Path.of("config", "db.properties");
    public static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/dictionary_db?createDatabaseIfNotExist=true"
                    + "&useSSL=false&allowPublicKeyRetrieval=true";

    private final Properties props;

    public AppConfig(Properties props) {
        this.props = props;
    }

    /** Loads the file if it exists; otherwise uses defaults (localhost, user root, empty password). */
    public static AppConfig load(Path file) {
        Properties p = new Properties();
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                p.load(in);
            } catch (IOException e) {
                System.err.println("Warning: could not read " + file + " - using defaults. (" + e.getMessage() + ")");
            }
        }
        return new AppConfig(p);
    }

    public String get(String key, String defaultValue) {
        return props.getProperty(key, defaultValue).trim();
    }

    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public DictionaryStore createStore() {
        String url = get("mysql.url", DEFAULT_URL);
        return new JdbcDictionaryStore(url, get("mysql.user", "root"), get("mysql.password", ""),
                "MySQL (" + url.split("\\?")[0] + ")");
    }
}
