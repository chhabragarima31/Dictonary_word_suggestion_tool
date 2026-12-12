package com.dictionary.concurrent;

import com.dictionary.service.DictionaryService;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Background task (Runnable) that writes a CSV backup every few seconds.
 * Runs on a daemon thread; stopped with interrupt(), which wakes it from sleep().
 */
public class BackupWorker implements Runnable {
    private final DictionaryService service;
    private final Path file;
    private final long intervalMillis;
    private final AtomicInteger backupsDone = new AtomicInteger();

    public BackupWorker(DictionaryService service, Path file, long intervalMillis) {
        this.service = service;
        this.file = file;
        this.intervalMillis = intervalMillis;
    }

    @Override
    public void run() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Thread.sleep(intervalMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();   // restore flag and leave the loop
                break;
            }
            backupNow();
        }
    }

    public void backupNow() {
        try {
            service.exportToCsv(file);
            backupsDone.incrementAndGet();
        } catch (IOException e) {
            System.err.println("[backup] failed: " + e.getMessage());
        }
    }

    public int getBackupsDone() {
        return backupsDone.get();
    }

    /** Creates, configures (daemon) and starts the worker thread. */
    public static Thread start(BackupWorker worker) {
        Thread t = new Thread(worker, "backup-worker");
        t.setDaemon(true);
        t.start();
        return t;
    }
}
