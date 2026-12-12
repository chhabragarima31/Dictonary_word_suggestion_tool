package com.dictionary.service;

import java.util.List;

/** Summary of a CSV import. */
public record ImportResult(int added, int updated, List<String> skipped) {
    public int total() {
        return added + updated;
    }
}
