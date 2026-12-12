# Architecture and Data Flow

## Layers
```
 ConsoleApp (ui)  ->  DictionaryService (service)  ->  DictionaryStore (storage interface)
                          |  ReportService (Streams)        |-- JdbcDictionaryStore -> MySQL
                          |  Validator                      '-- InMemoryStore (fallback / tests)
                          '-- CsvUtil (io)
 Main -> AppConfig (reads config/db.properties) -> builds the store; starts BackupWorker thread
```
- **ui** only reads input and prints output. It never touches the database or the collections.
- **service** holds the business rules and an in-memory `TreeMap<String, DictionaryEntry>` cache.
- **storage** hides the database behind the generic `Repository<K,T>` / `DictionaryStore` interfaces, so MySQL and the
  in-memory fallback are interchangeable (polymorphism / programming to an interface).

## Data flow: adding a word
1. User types word + definition in `ConsoleApp`.
2. `DictionaryService.addWord` validates (`Validator`), rejects duplicates (`DuplicateWordException`).
3. `store.save(entry)` runs an UPDATE-then-INSERT with a `PreparedStatement`.
4. Only if the database accepted it, the entry is put into the `TreeMap` (memory and DB never disagree).
5. Any `DictionaryException` is caught in `ConsoleApp.guarded(...)` and shown as a friendly message.

## Data flow: CSV import
`CsvUtil.read` -> parse records -> each row validated -> bad rows collected as "skipped" -> valid rows saved with
`store.saveAll` (one **transaction**, rolled back on failure) -> cache updated -> `ImportResult(added, updated, skipped)`.

## Design decisions
| Decision | Reason |
|---|---|
| TreeMap cache instead of HashMap | keeps words sorted; prefix search is `subMap` O(log n + k) instead of scanning everything |
| Key = lower-case word | case-insensitive lookup, original spelling kept in `word` |
| Plain, standard SQL | simple UPDATE/INSERT/SELECT/DELETE with `PreparedStatement`; easy to read and explain |
| Checked custom exceptions | callers are forced to handle expected failures (duplicate, not found, invalid, storage) |
| `synchronized` service methods | the backup thread reads the data while the console thread modifies it |
| Fallback to in-memory | a stopped MySQL server or wrong password does not crash the app; the user is warned |

## Concurrency
`BackupWorker` is a `Runnable` on a **daemon thread**: it `sleep()`s for the interval, then exports a CSV snapshot.
On exit `Main` calls `interrupt()` (which wakes it from `sleep`), `join()`s it, and takes a final backup.
