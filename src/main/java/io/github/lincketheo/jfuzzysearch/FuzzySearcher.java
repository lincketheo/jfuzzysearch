package io.github.lincketheo.jfuzzysearch;

import io.github.lincketheo.jfuzzysearch.models.StringMatchResult;

import java.util.List;

/**
 * A generic fuzzy search implementation
 */
public interface FuzzySearcher {

    /**
     * Add a searchable term to the fuzzy search database
     *
     * @param doc The thing to search for
     */
    void addDocument(String doc);

    /**
     * Search for a list of results from the fuzzy search database
     *
     * @param query The query to search for
     * @return A list of matches
     */
    List<StringMatchResult> search(String query);
}