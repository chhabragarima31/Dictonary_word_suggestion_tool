# Java Mini Dictionary (v2)

Console dictionary application built for *Programming in Java (25CSE0202)* – Project Milestone.
Words are stored in a **MySQL** database, cached in a sorted `TreeMap`,
and can be imported/exported as CSV.

## Features
- Add / search / update / remove words (case-insensitive), with full input validation
- Prefix suggestions (`TreeMap.subMap`) and "Did you mean" on a failed search
- Display A-Z, Z-A or by word length (`Comparable` / `Comparator`)
- **Persistent storage in MySQL with JDBC** (`PreparedStatement`, transactions); connection set in `config/db.properties`
- CSV import/export (quoted fields, commas, multi-line, Excel BOM; bad rows are skipped and reported)
- Stream API reports: words per letter, longest definitions, keyword-in-definition, grouping by length, statistics, paging
- Search history (recent + most searched, via `Deque` and `PriorityQueue`)
- Background thread that makes a CSV backup every N seconds (daemon `Runnable`)
- Custom exceptions; if the database is unreachable the app warns and falls back to in-memory mode

## Requirements
- JDK 17 or newer, IntelliJ IDEA (or any IDE with Maven support)
- **MySQL 8** installed and running (MySQL Server or XAMPP/WAMP/MySQL Workbench setup)

## Run it in IntelliJ
1. **File > Open** and select the project folder (the one containing `pom.xml`) > *Open as Project*.
2. Wait for Maven to download dependencies (first time only).
3. Open `src/main/java/com/dictionary/Main.java` and press the green Run button.
   (Run from the project root so `config/db.properties` is found – IntelliJ does this by default.)

Command line alternative: `mvn compile exec:java` &nbsp;|&nbsp; run tests: `mvn test`

## Setting up MySQL
1. Start the MySQL server.
2. Edit `config/db.properties` and set `mysql.user` and `mysql.password` (default user is `root`).
3. *(Optional)* run `sql/mysql_setup.sql` in MySQL Workbench. If you skip this, the app creates the database
   `dictionary_db` and the table `words` automatically (the URL contains `createDatabaseIfNotExist=true`;
   the user needs permission to create databases).

On start-up the console prints `Storage: MySQL (jdbc:mysql://localhost:3306/dictionary_db)`.
If MySQL cannot be reached (server stopped, wrong password) the app prints a warning and runs in
**in-memory mode** so it does not crash - but nothing is saved in that mode.

**Troubleshooting:** `Access denied` = wrong user/password; `Connection refused` = server not running or wrong port;
`Unknown database` = run `sql/mysql_setup.sql`.

## Project structure
```
pom.xml
config/db.properties          MySQL connection + backup settings
sql/                          mysql_setup.sql, sample_words.csv
docs/                         ARCHITECTURE.md, DATABASE.md, TESTING.md, SYLLABUS_MAPPING.md
src/main/java/com/dictionary/
  Main.java                   start-up, config, fallback, backup thread
  model/     DictionaryEntry          immutable entry, Comparable
  exception/ DictionaryException + InvalidInput / DuplicateWord / WordNotFound / Storage
  storage/   Repository<K,T>, DictionaryStore, JdbcDictionaryStore (MySQL), InMemoryStore (fallback)
  service/   DictionaryService, ReportService (Streams), Validator, ImportResult
  io/        CsvUtil
  concurrent/BackupWorker
  config/    AppConfig
  ui/        ConsoleApp
src/test/java/...             30 JUnit 5 tests (6 need MySQL running)
```

## CSV format
```
word,definition
"Java","A high-level, object-oriented programming language."
```
Importing an existing word updates its definition. Try `sql/sample_words.csv`.

## Documentation
See `docs/` – architecture and data flow, database design, test cases and evidence, syllabus mapping.

## Team
Add names, roll numbers and each member's contribution here (the rubric asks about individual contributions).
