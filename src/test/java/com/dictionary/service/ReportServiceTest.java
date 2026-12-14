package com.dictionary.service;

import com.dictionary.model.DictionaryEntry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ReportServiceTest {
    private final List<DictionaryEntry> data = List.of(
            new DictionaryEntry("Apple", "A round fruit"),
            new DictionaryEntry("Ant", "A small insect that lives in colonies"),
            new DictionaryEntry("Bat", "A flying mammal"),
            new DictionaryEntry("Cat", "A pet"));

    @Test
    void countsByFirstLetter() {
        Map<Character, Long> m = ReportService.countByFirstLetter(data);
        assertEquals(2L, m.get('A'));
        assertEquals(1L, m.get('B'));
        assertEquals(List.of('A', 'B', 'C'), List.copyOf(m.keySet()));
    }

    @Test
    void longestDefinitionsComeFirst() {
        List<DictionaryEntry> top = ReportService.longestDefinitions(data, 2);
        assertEquals("Ant", top.get(0).getWord());
        assertEquals(2, top.size());
    }

    @Test
    void keywordSearchInDefinitionsIsCaseInsensitive() {
        assertEquals(1, ReportService.searchInDefinitions(data, "FRUIT").size());
        assertTrue(ReportService.searchInDefinitions(data, "  ").isEmpty());
    }

    @Test
    void groupsByLengthAndAverages() {
        assertEquals(List.of("Ant", "Bat", "Cat"), ReportService.groupByWordLength(data).get(3));
        assertTrue(ReportService.averageDefinitionLength(data) > 0);
        assertEquals(0.0, ReportService.averageDefinitionLength(List.of()));
    }

    @Test
    void distinctLettersAndPaging() {
        assertEquals(List.of('A', 'B', 'C'), ReportService.distinctFirstLetters(data));
        assertEquals(2, ReportService.page(data, 1, 2).size());
        assertEquals("Cat", ReportService.page(data, 2, 3).get(0).getWord());
        assertTrue(ReportService.page(data, 5, 2).isEmpty());
        assertTrue(ReportService.page(data, 0, 2).isEmpty());
    }
}
