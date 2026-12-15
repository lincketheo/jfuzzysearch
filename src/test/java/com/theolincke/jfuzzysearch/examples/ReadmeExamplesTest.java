package com.theolincke.jfuzzysearch.examples;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.theolincke.jfuzzysearch.FuzzySearcher;
import com.theolincke.jfuzzysearch.StringDistance;
import com.theolincke.jfuzzysearch.StringFilter;
import com.theolincke.jfuzzysearch.models.StringQuery;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The examples in README.md, using only the public entry points. Keep the two in sync.
 */
class ReadmeExamplesTest {

    record Person(String name) {}

    @Test
    void fuzzySearch() {
        FuzzySearcher searcher = FuzzySearcher.createDefault();
        searcher.addDocument("hello world");
        searcher.addDocument("yellow bird");

        var results = searcher.search("helo wrld");

        assertEquals(1, results.size());
        assertEquals("hello world", results.get(0).text());
        assertEquals("[he]l[lo] [w]o[rld]", results.get(0).getHighlightedText("[", "]"));
    }

    @Test
    void customFuzzySearch() {
        FuzzySearcher searcher = FuzzySearcher.create(StringDistance.levenshtein(), 2);
        searcher.addDocument("hello world");
        assertEquals(1, searcher.search("helo").size());
    }

    @Test
    void stringFilter() {
        List<Person> people = List.of(new Person("Jon Smith"), new Person("John Doe"), new Person("Alice Doe"));

        StringFilter<Person> filter = StringFilter.create(Person::name);
        filter.setEntries(people);

        assertEquals(List.of(new Person("John Doe")), filter.getEntries("jon -smith"));
        assertEquals(List.of(new Person("Alice Doe")), filter.getEntries("\"Alice Doe\""));
        assertEquals(List.of(new Person("John Doe"), new Person("Alice Doe")), filter.getEntries("*doe"));
    }

    @Test
    void sameKindTermsCombineWithOr() {
        StringFilter<String> filter = StringFilter.create(s -> s);
        filter.setEntries(List.of("apple pie", "banana split", "cherry tart"));

        assertEquals(List.of("apple pie", "banana split"), filter.getEntries("+apple +banana"));
        assertEquals(List.of("cherry tart"), filter.getEntries("-apple -banana"));
        assertEquals(List.of("banana split"), filter.getEntries("+an -apple"));
    }

    @Test
    void ofIsTheSameAsCreate() {
        FuzzySearcher searcher = FuzzySearcher.of();
        searcher.addDocument("hello world");
        assertEquals(1, searcher.search("helo").size());
        assertTrue(FuzzySearcher.of(StringDistance.levenshtein(), 2).search("").isEmpty());

        StringFilter<String> filter = StringFilter.of(s -> s);
        filter.setEntries(List.of("hello", "world"));
        assertEquals(List.of("hello"), filter.getEntries("+hell"));
        StringFilter<String> custom = StringFilter.of(s -> s, FuzzySearcher::of);
        custom.setEntries(List.of("hello", "world"));
        assertEquals(List.of("hello"), custom.getEntries("+hell"));
    }

    @Test
    void queryTable() {
        StringFilter<String> filter = StringFilter.create(s -> s);
        filter.setEntries(List.of("Jane", "jane@site.com", "temp file", "Debug log", "info log"));

        assertEquals(List.of("jane@site.com"), filter.getEntries("*.com"));
        assertEquals(List.of("Jane", "jane@site.com", "Debug log", "info log"), filter.getEntries("-temp*"));
        assertEquals(List.of("jane@site.com", "temp file", "Debug log", "info log"), filter.getEntries("-\"Jane\""));
        assertEquals(List.of("Jane", "Debug log"), filter.getEntries("/^[A-Z]/"));
        // Regex is case sensitive, other terms are not
        assertEquals(
                List.of("Jane", "jane@site.com", "temp file", "Debug log", "info log"), filter.getEntries("-/debug/"));
        assertEquals(List.of("Debug log"), filter.getEntries("+DEBUG"));
    }

    @Test
    void compileQuery() {
        StringQuery q = StringQuery.compile("jon -smith admin*");

        assertEquals(List.of("jon"), q.fuzzyLike());
        assertEquals(List.of("smith"), q.notContains());
        assertEquals(List.of("admin%"), q.like());
    }
}
