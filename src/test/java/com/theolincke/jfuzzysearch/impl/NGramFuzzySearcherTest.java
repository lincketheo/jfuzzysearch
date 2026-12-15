package com.theolincke.jfuzzysearch.impl;

import static org.junit.jupiter.api.Assertions.*;

import com.theolincke.jfuzzysearch.models.IntRange;
import com.theolincke.jfuzzysearch.models.StringMatchResult;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class NGramFuzzySearcherTest {

    private static StringMatchResult searchOne(String doc, String query) {
        NGramFuzzySearcher searcher = new NGramFuzzySearcher();
        searcher.addDocument(doc);
        List<StringMatchResult> results = searcher.search(query);
        assertEquals(1, results.size(), "expected exactly one result");
        return results.get(0);
    }

    private static List<IntRange> ranges(int... bounds) {
        assertEquals(0, bounds.length % 2);
        IntRange[] out = new IntRange[bounds.length / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = new IntRange(bounds[2 * i], bounds[2 * i + 1]);
        }
        return List.of(out);
    }

    static Stream<Arguments> highlightCases() {
        return Stream.of(
                // Single word query
                Arguments.of("hello world", "helo", ranges(0, 2, 3, 4, 7, 8), "[he]l[l]o w[o]rld"),
                // Multi-word query, words at start of doc
                Arguments.of("hello world", "helo wrld", ranges(0, 2, 3, 5, 6, 7, 8, 11), "[he]l[lo] [w]o[rld]"),
                // Multi-word query, first matched word is not the first doc word
                Arguments.of(
                        "big yellow bird", "yellw brd", ranges(4, 8, 9, 10, 11, 12, 13, 15), "big [yell]o[w] [b]i[rd]"),
                // Leading and repeated whitespace
                Arguments.of(
                        "  hello   world", "helo wrld", ranges(2, 4, 5, 7, 10, 11, 12, 15), "  [he]l[lo]   [w]o[rld]"),
                // Query words in a different order than the doc
                Arguments.of("world hello", "helo wrld", ranges(6, 8, 9, 11, 0, 1, 2, 5), "[w]o[rld] [he]l[lo]"),
                // Case-insensitive, original case kept in highlight
                Arguments.of("Hello World", "HELO wrld", ranges(0, 2, 3, 5, 6, 7, 8, 11), "[He]l[lo] [W]o[rld]"));
    }

    @ParameterizedTest
    @MethodSource("highlightCases")
    void highlightsMatchCorrectPositions(
            String doc, String query, List<IntRange> expectedMatches, String expectedHighlight) {
        StringMatchResult r = searchOne(doc, query);
        assertEquals(expectedMatches, r.matches());
        assertEquals(expectedHighlight, r.getHighlightedText("[", "]"));
    }

    @Test
    void phraseSpansStayInsideDocument() {
        NGramFuzzySearcher searcher = new NGramFuzzySearcher();
        searcher.addDocument("hello world");
        searcher.addDocument("hello darkness my old friend");
        searcher.addDocument("  mellow   yellow   fellow  ");

        for (String query : List.of("helo wrld", "yello fello", "frend helo")) {
            for (StringMatchResult r : searcher.search(query)) {
                for (IntRange span : r.matches()) {
                    assertTrue(
                            span.start() >= 0
                                    && span.start() < span.end()
                                    && span.end() <= r.text().length(),
                            "span " + span + " out of bounds for '" + r.text() + "' with query '" + query + "'");
                }
            }
        }
    }

    @Test
    void emptyQueryReturnsAllDocumentsWithScoreOne() {
        NGramFuzzySearcher searcher = new NGramFuzzySearcher();
        searcher.addDocument("hello world");
        searcher.addDocument("yellow bird");

        List<StringMatchResult> results = searcher.search("");

        assertEquals(2, results.size());
        for (int i = 0; i < results.size(); i++) {
            StringMatchResult r = results.get(i);
            assertEquals(i, r.index());
            assertEquals(1.0, r.score());
            assertEquals(List.of(new IntRange(0, r.text().length())), r.matches());
        }
    }

    @Test
    void multiWordQueryRequiresEveryWord() {
        NGramFuzzySearcher searcher = new NGramFuzzySearcher();
        searcher.addDocument("hello world");
        searcher.addDocument("hello there");

        List<StringMatchResult> results = searcher.search("helo wrld");

        assertEquals(1, results.size());
        assertEquals("hello world", results.get(0).text());
    }

    @Test
    void resultsAreSortedBestFirstAndKeepInsertionIndex() {
        NGramFuzzySearcher searcher = new NGramFuzzySearcher();
        searcher.addDocument("hello darkness my old friend");
        searcher.addDocument("hello world");

        List<StringMatchResult> results = searcher.search("hello");

        assertEquals(2, results.size());
        assertEquals("hello world", results.get(0).text());
        assertEquals(1, results.get(0).index());
        assertEquals(0, results.get(1).index());
        assertTrue(results.get(0).score() >= results.get(1).score());
    }

    @Test
    void noMatchReturnsEmpty() {
        NGramFuzzySearcher searcher = new NGramFuzzySearcher();
        searcher.addDocument("hello world");

        assertTrue(searcher.search("zzzz").isEmpty());
        assertTrue(searcher.search("zzzz qqqq").isEmpty());
    }
}
