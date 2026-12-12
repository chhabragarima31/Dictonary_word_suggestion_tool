package com.dictionary.ui;

import com.dictionary.exception.DictionaryException;
import com.dictionary.model.DictionaryEntry;
import com.dictionary.service.DictionaryService;
import com.dictionary.service.ImportResult;
import com.dictionary.service.ReportService;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Menu-driven console front-end. Contains no business logic - it only talks to the service layer. */
public class ConsoleApp {

    /** Thrown when System.in is closed (Ctrl+D / end of piped input) so the app can exit cleanly. */
    private static class InputClosedException extends RuntimeException {
    }

    private final DictionaryService service;
    private final BufferedReader in = new BufferedReader(new InputStreamReader(System.in));

    public ConsoleApp(DictionaryService service) {
        this.service = service;
    }

    public void run() {
        System.out.println("======================================");
        System.out.println("          JAVA MINI DICTIONARY");
        System.out.println("======================================");
        System.out.println("Storage: " + service.storageDescription());

        try {
            boolean running = true;
            while (running) {
                showMenu();
                switch (readInt("Enter your choice: ")) {
                    case 1 -> guarded(this::addWord);
                    case 2 -> guarded(this::searchWord);
                    case 3 -> showSuggestions();
                    case 4 -> displayAll();
                    case 5 -> guarded(this::updateWord);
                    case 6 -> guarded(this::removeWord);
                    case 7 -> guarded(this::importCsv);
                    case 8 -> guarded(this::exportCsv);
                    case 9 -> reportsMenu();
                    case 10 -> showHistory();
                    case 0 -> running = false;
                    default -> System.out.println("Invalid choice. Please select 0-10.");
                }
            }
        } catch (InputClosedException e) {
            System.out.println("\nInput closed - exiting.");
        }
        System.out.println("Thank you for using the Dictionary!");
    }

    // -------------------------------------------------------------- helpers

    @FunctionalInterface
    private interface Action {
        void run() throws DictionaryException, IOException;
    }

    /** Runs an action and turns expected failures into friendly messages instead of crashes. */
    private void guarded(Action action) {
        try {
            action.run();
        } catch (DictionaryException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("File error: " + e.getMessage());
        }
    }

    private String ask(String prompt) {
        System.out.print(prompt);
        try {
            String line = in.readLine();
            if (line == null) {
                throw new InputClosedException();
            }
            return line.trim();
        } catch (IOException e) {
            throw new InputClosedException();
        }
    }

    private int readInt(String prompt) {
        try {
            return Integer.parseInt(ask(prompt));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void showMenu() {
        System.out.println("\n-------------- MENU --------------");
        System.out.println(" 1. Add a word");
        System.out.println(" 2. Search for a word");
        System.out.println(" 3. Get prefix suggestions");
        System.out.println(" 4. Display all words (A-Z / Z-A / by length)");
        System.out.println(" 5. Update a definition");
        System.out.println(" 6. Remove a word");
        System.out.println(" 7. Import from CSV");
        System.out.println(" 8. Export to CSV");
        System.out.println(" 9. Reports");
        System.out.println("10. Search history");
        System.out.println(" 0. Exit");
        System.out.println("----------------------------------");
        System.out.println("Total words: " + service.size());
    }

    private void printEntries(List<DictionaryEntry> list) {
        for (int i = 0; i < list.size(); i++) {
            System.out.println((i + 1) + ". " + list.get(i));
        }
    }

    // -------------------------------------------------------------- actions

    private void addWord() throws DictionaryException {
        String word = ask("Enter word: ");
        String definition = ask("Enter definition: ");
        service.addWord(word, definition);
        System.out.println("Word added successfully.");
    }

    private void searchWord() throws DictionaryException {
        String word = ask("Enter word to search: ");
        try {
            System.out.println("\n" + service.searchWord(word));
        } catch (com.dictionary.exception.WordNotFoundException e) {
            System.out.println(e.getMessage());
            List<DictionaryEntry> similar = service.getPrefixSuggestions(word);
            if (!similar.isEmpty()) {
                System.out.println("Did you mean:");
                printEntries(similar);
            }
        }
    }

    private void showSuggestions() {
        List<DictionaryEntry> list = service.getPrefixSuggestions(ask("Enter starting letters (prefix): "));
        if (list.isEmpty()) {
            System.out.println("No matching words found.");
        } else {
            System.out.println("\nSuggestions:");
            printEntries(list);
        }
    }

    private void displayAll() {
        if (service.size() == 0) {
            System.out.println("The dictionary is empty.");
            return;
        }
        String order = ask("Order: 1) A-Z  2) Z-A  3) shortest word first  [1]: ");
        Comparator<DictionaryEntry> cmp = switch (order) {
            case "2" -> Comparator.<DictionaryEntry>naturalOrder().reversed();
            case "3" -> Comparator.comparingInt((DictionaryEntry e) -> e.getWord().length())
                    .thenComparing(Comparator.naturalOrder());
            default -> Comparator.naturalOrder();
        };
        System.out.println("\n----------- DICTIONARY -----------");
        printEntries(service.getAll(cmp));
    }

    private void updateWord() throws DictionaryException {
        String word = ask("Enter word to update: ");
        String definition = ask("Enter new definition: ");
        System.out.println("Updated: " + service.updateDefinition(word, definition));
    }

    private void removeWord() throws DictionaryException {
        service.removeWord(ask("Enter word to remove: "));
        System.out.println("Word removed successfully.");
    }

    private void importCsv() throws DictionaryException, IOException {
        ImportResult r = service.importFromCsv(Path.of(ask("Enter CSV file path: ")));
        System.out.println(r.added() + " added, " + r.updated() + " updated, " + r.skipped().size() + " skipped.");
        r.skipped().forEach(s -> System.out.println("  skipped - " + s));
    }

    private void exportCsv() throws IOException {
        String path = ask("Enter export file name [dictionary.csv]: ");
        if (path.isEmpty()) {
            path = "dictionary.csv";
        }
        service.exportToCsv(Path.of(path));
        System.out.println("Dictionary exported successfully to: " + path);
    }

    private void showHistory() {
        List<String> recent = service.getRecentSearches();
        if (recent.isEmpty()) {
            System.out.println("No searches yet.");
            return;
        }
        System.out.println("Recent searches (newest first): " + String.join(", ", recent));
        System.out.println("Most searched:");
        for (Map.Entry<String, Integer> e : service.getMostSearched(3)) {
            System.out.println("  " + e.getKey() + " - " + e.getValue() + " time(s)");
        }
    }

    // -------------------------------------------------------------- reports (Stream API)

    private void reportsMenu() {
        List<DictionaryEntry> all = service.snapshot();
        if (all.isEmpty()) {
            System.out.println("The dictionary is empty.");
            return;
        }
        System.out.println("\n--- REPORTS ---");
        System.out.println("1. Words per starting letter");
        System.out.println("2. Longest definitions (top 3)");
        System.out.println("3. Find keyword inside definitions");
        System.out.println("4. Words grouped by length");
        System.out.println("5. Summary statistics");
        System.out.println("6. Paged listing");
        switch (readInt("Choose report: ")) {
            case 1 -> ReportService.countByFirstLetter(all).forEach((k, v) -> System.out.println("  " + k + " : " + v));
            case 2 -> printEntries(ReportService.longestDefinitions(all, 3));
            case 3 -> {
                List<DictionaryEntry> hits = ReportService.searchInDefinitions(all, ask("Keyword: "));
                if (hits.isEmpty()) {
                    System.out.println("No definition contains that keyword.");
                } else {
                    printEntries(hits);
                }
            }
            case 4 -> ReportService.groupByWordLength(all)
                    .forEach((len, words) -> System.out.println("  " + len + " letters: " + String.join(", ", words)));
            case 5 -> {
                System.out.println("  Total words           : " + all.size());
                System.out.println("  Letters in use        : " + ReportService.distinctFirstLetters(all));
                System.out.printf("  Avg definition length : %.1f characters%n", ReportService.averageDefinitionLength(all));
            }
            case 6 -> {
                int page = readInt("Page number: ");
                List<DictionaryEntry> p = ReportService.page(all, page, 5);
                if (p.isEmpty()) {
                    System.out.println("No entries on that page (5 per page).");
                } else {
                    printEntries(p);
                }
            }
            default -> System.out.println("Invalid report choice.");
        }
    }
}
