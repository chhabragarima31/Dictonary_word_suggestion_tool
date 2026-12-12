# Testing

Run all automated tests: `mvn test` (or right-click `src/test/java` > *Run All Tests* in IntelliJ).

## Automated test evidence
Last run (MySQL 8.0 server running): **30 tests found, 30 successful, 0 failed**
(`DictionaryServiceTest` 13, `ReportServiceTest` 5, `CsvTest` 6, `JdbcDictionaryStoreTest` 6).
The 6 JDBC tests talk to a real MySQL server using a **separate database `dictionary_test`** (your real data in
`dictionary_db` is never touched). User/password come from `config/db.properties`. If MySQL is not running these 6 tests
are reported as *skipped*, not failed. **Start MySQL before running `mvn test` to get the full evidence.**

| # | Area | Test case | Expected |
|---|---|---|---|
| 1 | Add | add a new word | size increases |
| 2 | Add | add `APPLE` when `Apple` exists | `DuplicateWordException` |
| 3 | Validation | blank / null word or definition | `InvalidInputException` |
| 4 | Validation | `bad;word`, 101-character word | `InvalidInputException` |
| 5 | Search | `"  aPPle "` | finds `Apple` (case-insensitive, trimmed) |
| 6 | Search | unknown word | `WordNotFoundException` |
| 7 | Prefix | `APP` | `Apple, Apply` sorted; empty prefix gives empty list |
| 8 | Update | update definition | new definition, original spelling kept; unknown word throws |
| 9 | Remove | remove twice | second time `WordNotFoundException` |
| 10 | Ordering | Z-A comparator | `Banana, Apply, Apple` |
| 11 | History | search apple, banana, apple | recent = Apple, Banana; most searched = Apple (2) |
| 12 | History | 15 searches | only 10 kept |
| 13 | Concurrency | 8 threads add 50 words each | exactly 403 words, no lost updates |
| 14 | Reports | per-letter count, longest definitions, keyword search, grouping, average, distinct letters, paging | correct values, edge cases (empty keyword, page 0) |
| 15 | CSV | quoted commas, `""` escapes, multi-line field, BOM, CRLF, blank lines | parsed correctly |
| 16 | CSV | export then import | identical data |
| 17 | CSV | file with bad rows | good rows imported, 3 bad rows reported as skipped, existing word updated |
| 18 | CSV | missing file | `IOException` with clear message |
| 19 | JDBC | save, find, update, delete | correct, delete twice returns false |
| 20 | JDBC | `saveAll` | all rows stored (transaction) |
| 21 | JDBC | definition `x'); DROP TABLE words; --` | stored as plain text, table intact |
| 22 | JDBC | restart (new store, same database) | data still present |
| 22b | JDBC | text with accents, symbols, CJK | stored and read back unchanged (utf8mb4) |
| 23 | JDBC | wrong port / wrong credentials | `StorageException` |

## Manual console test (run on MySQL)
- Add `Java`, add `Java` again -> "already exists" message, no crash.
- Add `bad;word` -> validation message.
- Search `java` -> found; search `zzz` -> not found message.
- Close the program, start again -> all words are still there; check with `SELECT * FROM words;` in MySQL Workbench.
- Stop MySQL (or use a wrong password) and start the app -> warning + in-memory fallback, no crash.
- End input mid-way (Ctrl+D) -> "Input closed - exiting", no stack trace.
- After exit, `backup/dictionary_backup.csv` exists (backup thread + final backup).

## Suggested demo script (5 minutes)
1. Show `config/db.properties`, start the app, point out `Storage: MySQL (...)`.
2. Add, search (mixed case), prefix suggestions, update, remove.
3. Import `sql/sample_words.csv`, then show a report (words per letter, keyword search).
4. Exit, restart, show data persisted. Open MySQL Workbench and run `SELECT * FROM dictionary_db.words;` to show the rows.
5. Run `mvn test` and show the green results.
