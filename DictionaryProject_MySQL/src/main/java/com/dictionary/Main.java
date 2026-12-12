package com.dictionary;

import com.dictionary.concurrent.BackupWorker;
import com.dictionary.config.AppConfig;
import com.dictionary.exception.DictionaryException;
import com.dictionary.service.DictionaryService;
import com.dictionary.storage.DictionaryStore;
import com.dictionary.storage.InMemoryStore;
import com.dictionary.ui.ConsoleApp;

import java.nio.file.Path;

public class Main {

    public static void main(String[] args) {
        AppConfig config = AppConfig.load(AppConfig.DEFAULT_FILE);

        DictionaryService service = createService(config);
        if (service == null) {
            return;
        }
        if (service.size() == 0) {
            addSampleWords(service);
        }

        // Background CSV backup (daemon thread). Disable with backup.interval.seconds=0
        int seconds = config.getInt("backup.interval.seconds", 60);
        BackupWorker worker = null;
        Thread backupThread = null;
        if (seconds > 0) {
            worker = new BackupWorker(service, Path.of(config.get("backup.file", "backup/dictionary_backup.csv")),
                    seconds * 1000L);
            backupThread = BackupWorker.start(worker);
        }

        new ConsoleApp(service).run();

        if (backupThread != null) {
            backupThread.interrupt();
            try {
                backupThread.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            worker.backupNow();                       // final backup on exit
        }
    }

    private static DictionaryService createService(AppConfig config) {
        DictionaryStore store = config.createStore();
        try {
            store.initialize();
            return new DictionaryService(store);
        } catch (DictionaryException e) {
            System.err.println("WARNING: " + e.getMessage());
            System.err.println("Check that MySQL is running and config/db.properties has the right user/password.");
            System.err.println("Falling back to in-memory storage - changes will NOT be saved.");
            try {
                return new DictionaryService(new InMemoryStore());
            } catch (DictionaryException ex) {
                throw new IllegalStateException(ex);
            }
        }
    }

    private static void addSampleWords(DictionaryService s) {
        String[][] samples = {
                {"Algorithm", "A step-by-step procedure for solving a problem."},
                {"Array", "A collection that stores multiple values of the same type."},
                {"Class", "A blueprint used to create objects in Java."},
                {"Encapsulation", "Wrapping data and methods into a single unit."},
                {"Inheritance", "A mechanism where one class acquires features of another class."},
                {"Polymorphism", "The ability of an object or method to take many forms."}
        };
        for (String[] w : samples) {
            try {
                s.addWord(w[0], w[1]);
            } catch (DictionaryException e) {
                System.err.println("Could not add sample word " + w[0] + ": " + e.getMessage());
            }
        }
    }
}
