package com.theolincke.jfuzzysearch;

import com.theolincke.jfuzzysearch.models.StringQuery;
import com.theolincke.jfuzzysearch.stringfilter.impl.FuzzyInMemoryStringFilter;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Filters a list of objects in memory with a query string, for example {@code jon -smith}. See
 * {@link StringQuery#compile(String)} for the query language.
 *
 * @param <T> the type of the entries
 */
public interface StringFilter<T> {

    /**
     * Create a thread-safe filter that uses {@link FuzzySearcher#createDefault()} for fuzzy terms.
     *
     * @param text gives the text to match for each entry
     */
    static <T> StringFilter<T> create(Function<T, String> text) {
        return create(text, FuzzySearcher::createDefault);
    }

    /**
     * Create a thread-safe filter with a custom fuzzy searcher.
     *
     * @param text     gives the text to match for each entry
     * @param searcher creates a new, empty searcher each time the entries change
     */
    static <T> StringFilter<T> create(Function<T, String> text, Supplier<FuzzySearcher> searcher) {
        return new FuzzyInMemoryStringFilter<>(searcher, text);
    }

    /**
     * Same as {@link #create(Function)}.
     */
    static <T> StringFilter<T> of(Function<T, String> text) {
        return create(text);
    }

    /**
     * Same as {@link #create(Function, Supplier)}.
     */
    static <T> StringFilter<T> of(Function<T, String> text, Supplier<FuzzySearcher> searcher) {
        return create(text, searcher);
    }

    /**
     * Replace the entries and rebuild the index.
     */
    void setEntries(List<T> entries);

    /**
     * Return the entries that match a compiled query.
     */
    List<T> getEntries(StringQuery query);

    /**
     * Return the entries that match a query string.
     */
    default List<T> getEntries(String query) {
        return getEntries(StringQuery.compile(query));
    }
}
