# Database Design

Database `dictionary_db`, one table `words` (MySQL 8, utf8mb4):

| Column | Type | Notes |
|---|---|---|
| `word_key` | VARCHAR(100) PRIMARY KEY | lower-case, trimmed word - used for lookup |
| `word` | VARCHAR(100) NOT NULL | original spelling, e.g. `Java` |
| `definition` | VARCHAR(1000) NOT NULL | |

Script: `sql/mysql_setup.sql` (the app also runs `CREATE TABLE IF NOT EXISTS` on start-up).

## JDBC usage (syllabus: DriverManager, Connection, PreparedStatement, ResultSet)
| Operation | SQL (all parameters bound with `?`) |
|---|---|
| Create | `INSERT INTO words (word_key, word, definition) VALUES (?, ?, ?)` |
| Read all | `SELECT word, definition FROM words ORDER BY word_key` |
| Read one | `SELECT word, definition FROM words WHERE word_key = ?` |
| Update | `UPDATE words SET word = ?, definition = ? WHERE word_key = ?` |
| Delete | `DELETE FROM words WHERE word_key = ?` |

- Save = UPDATE first, INSERT if no row changed (portable "upsert").
- Bulk import uses `setAutoCommit(false)` + `commit()` / `rollback()`.
- Every `Connection`, `PreparedStatement`, `ResultSet` is closed by try-with-resources.
- `SQLException` is wrapped in `StorageException`, so no JDBC types leak into the UI.
- Values are never concatenated into SQL - see test `sqlInjectionAttemptIsStoredAsPlainText`.
