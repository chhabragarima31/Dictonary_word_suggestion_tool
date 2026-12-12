# Syllabus / Rubric Mapping

| Syllabus topic | Where in the project |
|---|---|
| OOP: classes, constructors, encapsulation, interfaces, polymorphism | `DictionaryEntry`; `DictionaryStore` interface with `JdbcDictionaryStore` / `InMemoryStore` |
| Exceptions: custom, checked, try/catch/finally, multi-catch, propagation | `exception` package; `ConsoleApp.guarded`; `Main.createService` |
| Strings / wrappers | `Validator` (regex), `Integer.parseInt` in `ConsoleApp.readInt` |
| Collections: TreeMap, HashMap, LinkedHashMap, ArrayDeque, PriorityQueue | `DictionaryService` (cache, history, most-searched), CSV import |
| Comparable / Comparator, Collections sorting | `DictionaryEntry.compareTo`; Z-A and by-length ordering in `ConsoleApp.displayAll` |
| Threads: Runnable, sleep, join, interrupt, daemon, synchronized | `BackupWorker`, `Main`, `DictionaryService` |
| JDBC: DriverManager, PreparedStatement, CRUD, ResultSet, transactions | `JdbcDictionaryStore` (MySQL) |
| Lambdas and Streams | `ReportService` (filter, map, sorted, distinct, limit, skip, groupingBy) |
| Generics | `Repository<K, T>` |
| File handling: text/CSV read-write, validation, import/export | `CsvUtil`, `DictionaryService.importFromCsv/exportToCsv` |
| Testing | `src/test` - 30 JUnit 5 tests, see `TESTING.md` |

| Rubric item (25 marks) | Evidence |
|---|---|
| Functional completeness and integration (7) | all menu features work with a real database; modules integrated through the service layer |
| Reliability, testing, code quality (4) | validation, custom exceptions, fallback mode, clean shutdown on closed input, 30 tests |
| GitHub, documentation, readiness (4) | `README.md`, `docs/`, `.gitignore`, `pom.xml` - **commit regularly with meaningful messages** |
| Demonstration (4) | suggested demo script in `TESTING.md` |
| Technical understanding (4) | this table and `ARCHITECTURE.md` |
| Communication and individual understanding (2) | each member should be able to explain at least one package |
