package com.theolincke.jfuzzysearch;

import com.theolincke.jfuzzysearch.impl.NGramFuzzySearcher;
import com.theolincke.jfuzzysearch.models.StringMatchResult;
import java.util.List;

/**
 * A generic fuzzy search implementation
 */
public interface FuzzySearcher {

    /**
     * Create the default fuzzy searcher: n-gram candidates (trigrams) ranked by Levenshtein similarity.
     */
    static FuzzySearcher createDefault() {
        return new NGramFuzzySearcher();
    }

    /**
     * Create an n-gram fuzzy searcher with a custom similarity metric and n-gram size.
     *
     * @param distance  ranks candidate documents, for example {@link StringDistance#levenshtein()}
     * @param ngramSize size of the n-grams used to find candidates (the default is 3)
     */
    static FuzzySearcher create(StringDistance distance, int ngramSize) {
        return new NGramFuzzySearcher(distance, ngramSize);
    }

    /**
     * Same as {@link #createDefault()}.
     */
    static FuzzySearcher of() {
        return createDefault();
    }

    /**
     * Same as {@link #create(StringDistance, int)}.
     */
    static FuzzySearcher of(StringDistance distance, int ngramSize) {
        return create(distance, ngramSize);
    }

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
