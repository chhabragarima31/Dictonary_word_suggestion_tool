package com.dictionary.service;

import com.dictionary.model.DictionaryEntry;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Stream-API based reports over a collection of entries. Pure functions: no state, no side effects. */
public final class ReportService {
    private ReportService() {
    }

    /** Number of words per starting letter, e.g. {A=2, C=1}. */
    public static Map<Character, Long> countByFirstLetter(Collection<DictionaryEntry> entries) {
        return entries.stream().collect(Collectors.groupingBy(
                e -> Character.toUpperCase(e.getWord().charAt(0)),
                TreeMap::new,
                Collectors.counting()));
    }

    /** The n entries with the longest definitions (longest first). */
    public static List<DictionaryEntry> longestDefinitions(Collection<DictionaryEntry> entries, int n) {
        return entries.stream()
                .sorted(Comparator.comparingInt((DictionaryEntry e) -> e.getDefinition().length()).reversed()
                        .thenComparing(Comparator.naturalOrder()))
                .limit(n)
                .toList();
    }

    /** Entries whose definition contains the keyword (case-insensitive), A-Z. */
    public static List<DictionaryEntry> searchInDefinitions(Collection<DictionaryEntry> entries, String keyword) {
        String k = keyword.trim().toLowerCase();
        if (k.isEmpty()) {
            return List.of();
        }
        return entries.stream()
                .filter(e -> e.getDefinition().toLowerCase().contains(k))
                .sorted()
                .toList();
    }

    /** Words grouped by their length, e.g. {5=[Array, Class]}. */
    public static Map<Integer, List<String>> groupByWordLength(Collection<DictionaryEntry> entries) {
        return entries.stream().sorted().collect(Collectors.groupingBy(
                e -> e.getWord().length(),
                TreeMap::new,
                Collectors.mapping(DictionaryEntry::getWord, Collectors.toList())));
    }

    public static double averageDefinitionLength(Collection<DictionaryEntry> entries) {
        return entries.stream().mapToInt(e -> e.getDefinition().length()).average().orElse(0);
    }

    /** Sorted list of the distinct first letters in use. */
    public static List<Character> distinctFirstLetters(Collection<DictionaryEntry> entries) {
        return entries.stream()
                .map(e -> Character.toUpperCase(e.getWord().charAt(0)))
                .distinct()
                .sorted()
                .toList();
    }

    /** One page of A-Z results (1-based page number) using skip() and limit(). */
    public static List<DictionaryEntry> page(Collection<DictionaryEntry> entries, int pageNumber, int pageSize) {
        if (pageNumber < 1 || pageSize < 1) {
            return List.of();
        }
        return entries.stream()
                .sorted()
                .skip((long) (pageNumber - 1) * pageSize)
                .limit(pageSize)
                .toList();
    }
}
