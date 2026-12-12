package com.dictionary.storage;

import com.dictionary.exception.StorageException;
import com.dictionary.model.DictionaryEntry;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * MySQL implementation using plain JDBC (DriverManager, PreparedStatement, ResultSet).
 *
 * Every operation uses try-with-resources and PreparedStatement parameter binding
 * (no string concatenation => no SQL injection).
 */
public class JdbcDictionaryStore implements DictionaryStore {

    private static final String CREATE_TABLE =
            "CREATE TABLE IF NOT EXISTS words ("
                    + " word_key   VARCHAR(100)  NOT NULL PRIMARY KEY,"
                    + " word       VARCHAR(100)  NOT NULL,"
                    + " definition VARCHAR(1000) NOT NULL)";
    private static final String SELECT_ALL = "SELECT word, definition FROM words ORDER BY word_key";
    private static final String SELECT_ONE = "SELECT word, definition FROM words WHERE word_key = ?";
    private static final String UPDATE = "UPDATE words SET word = ?, definition = ? WHERE word_key = ?";
    private static final String INSERT = "INSERT INTO words (word_key, word, definition) VALUES (?, ?, ?)";
    private static final String DELETE = "DELETE FROM words WHERE word_key = ?";

    private final String url;
    private final String user;
    private final String password;
    private final String label;

    public JdbcDictionaryStore(String url, String user, String password, String label) {
        this.url = url;
        this.user = user;
        this.password = password;
        this.label = label;
    }

    @Override
    public String describe() {
        return label;
    }

    private Connection connect() throws SQLException {
        if (user == null || user.isEmpty()) {
            return DriverManager.getConnection(url);
        }
        return DriverManager.getConnection(url, user, password);
    }

    @Override
    public void initialize() throws StorageException {
        try (Connection con = connect(); Statement st = con.createStatement()) {
            st.executeUpdate(CREATE_TABLE);
        } catch (SQLException e) {
            throw new StorageException("Could not connect to / prepare database (" + label + "): " + e.getMessage(), e);
        }
    }

    @Override
    public List<DictionaryEntry> findAll() throws StorageException {
        List<DictionaryEntry> result = new ArrayList<>();
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
        } catch (SQLException e) {
            throw new StorageException("Failed to read words: " + e.getMessage(), e);
        }
        return result;
    }

    @Override
    public Optional<DictionaryEntry> findById(String key) throws StorageException {
        try (Connection con = connect(); PreparedStatement ps = con.prepareStatement(SELECT_ONE)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new StorageException("Failed to read word: " + e.getMessage(), e);
        }
    }

    @Override
    public void save(DictionaryEntry entry) throws StorageException {
        try (Connection con = connect()) {
            upsert(con, entry);
        } catch (SQLException e) {
            throw new StorageException("Failed to save word: " + e.getMessage(), e);
        }
    }

    /** Saves all items in ONE transaction: either every row is stored or none. */
    @Override
    public void saveAll(Collection<? extends DictionaryEntry> items) throws StorageException {
        try (Connection con = connect()) {
            con.setAutoCommit(false);
            try {
                for (DictionaryEntry entry : items) {
                    upsert(con, entry);
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new StorageException("Bulk save failed (rolled back): " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(String key) throws StorageException {
        try (Connection con = connect(); PreparedStatement ps = con.prepareStatement(DELETE)) {
            ps.setString(1, key);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new StorageException("Failed to delete word: " + e.getMessage(), e);
        }
    }

    // UPDATE first; if no row was touched, INSERT. Simple and portable.
    private void upsert(Connection con, DictionaryEntry entry) throws SQLException {
        try (PreparedStatement up = con.prepareStatement(UPDATE)) {
            up.setString(1, entry.getWord());
            up.setString(2, entry.getDefinition());
            up.setString(3, entry.key());
            if (up.executeUpdate() > 0) {
                return;
            }
        }
        try (PreparedStatement in = con.prepareStatement(INSERT)) {
            in.setString(1, entry.key());
            in.setString(2, entry.getWord());
            in.setString(3, entry.getDefinition());
            in.executeUpdate();
        }
    }

    private DictionaryEntry map(ResultSet rs) throws SQLException {
        return new DictionaryEntry(rs.getString("word"), rs.getString("definition"));
    }
}
