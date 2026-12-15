package com.theolincke.jfuzzysearch.stringfilter.impl;

import com.theolincke.jfuzzysearch.FuzzySearcher;
import com.theolincke.jfuzzysearch.StringFilter;
import com.theolincke.jfuzzysearch.models.StringQuery;
import java.util.List;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * A Fuzzy Detection Filter will use a fuzzy searcher to filter entries - every time entries are reset, the filter also
 * resets All methods are thread safe
 */
public class FuzzyInMemoryStringFilter<T> implements StringFilter<T> {
    private final Function<T, String> mGetFilterText;
    private final Supplier<FuzzySearcher> mCreateSearcher;
    private FuzzySearcher mSearcher = null;
    private List<T> mEntries = List.of();
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    public FuzzyInMemoryStringFilter(Supplier<FuzzySearcher> createSearcher, Function<T, String> getQueryText) {
        mGetFilterText = getQueryText;
        mCreateSearcher = createSearcher;
    }

    @Override
    public void setEntries(List<T> entries) {
        FuzzySearcher newSearcher = mCreateSearcher.get();
        entries.forEach(entry -> newSearcher.addDocument(mGetFilterText.apply(entry)));

        lock.writeLock().lock();
        try {
            mEntries = entries;
            mSearcher = newSearcher;
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public List<T> getEntries(StringQuery query) {
        lock.readLock().lock();
        try {
            if (mEntries.isEmpty()) {
                return List.of();
            }

            List<T> candidates = getCandidates(query);
            return candidates.stream()
                    .filter(value -> matches(query, mGetFilterText.apply(value)))
                    .toList();
        } finally {
            lock.readLock().unlock();
        }
    }

    private List<T> getCandidates(StringQuery query) {
        if (query.fuzzyLike() != null && !query.fuzzyLike().isEmpty() && mSearcher != null) {
            return mSearcher.search(String.join(" ", query.fuzzyLike())).stream()
                    .map(it -> mEntries.get(it.index()))
                    .toList();
        }
        return mEntries;
    }

    private static boolean matches(StringQuery query, String value) {
        if (value == null) {
            return false;
        }

        String compareValue = isCaseSensitive(query) ? value : value.toLowerCase();

        return matchesLike(query, compareValue)
                && matchesNotLike(query, compareValue)
                && matchesContains(query, compareValue)
                && matchesNotContains(query, compareValue)
                && matchesEquals(query, compareValue)
                && matchesNotEquals(query, compareValue)
                && matchesIn(query, compareValue)
                && matchesNotIn(query, compareValue)
                && containsRegex(query, value)
                && notContainsRegex(query, value); // Ignore fuzzy
    }

    private static boolean isCaseSensitive(StringQuery query) {
        return query.caseSensitive() != null && query.caseSensitive();
    }

    private static boolean matchesLike(StringQuery query, String value) {
        if (query.like() == null || query.like().isEmpty()) {
            return true;
        }

        return query.like().stream().anyMatch(pattern -> {
            String comparePattern = isCaseSensitive(query) ? pattern : pattern.toLowerCase();
            return matchesLikePattern(value, comparePattern);
        });
    }

    private static boolean matchesNotLike(StringQuery query, String value) {
        if (query.notLike() == null || query.notLike().isEmpty()) {
            return true;
        }

        return query.notLike().stream().noneMatch(pattern -> {
            String comparePattern = isCaseSensitive(query) ? pattern : pattern.toLowerCase();
            return matchesLikePattern(value, comparePattern);
        });
    }

    private static boolean matchesLikePattern(String value, String pattern) {
        // % = .* (any characters)
        // _ = . (single character)
        String regexPattern =
                "^" + pattern.replace(".", "\\.").replace("%", ".*").replace("_", ".") + "$";
        return value.matches(regexPattern);
    }

    private static boolean matchesContains(StringQuery query, String value) {
        if (query.contains() == null || query.contains().isEmpty()) {
            return true;
        }

        return query.contains().stream().anyMatch(term -> {
            String compareTerm = isCaseSensitive(query) ? term : term.toLowerCase();
            return value.contains(compareTerm);
        });
    }

    private static boolean matchesNotContains(StringQuery query, String value) {
        if (query.notContains() == null || query.notContains().isEmpty()) {
            return true;
        }

        return query.notContains().stream().noneMatch(term -> {
            String compareTerm = isCaseSensitive(query) ? term : term.toLowerCase();
            return value.contains(compareTerm);
        });
    }

    private static boolean matchesEquals(StringQuery query, String value) {
        if (query.equals() == null || query.equals().isEmpty()) {
            return true;
        }

        return query.equals().stream().anyMatch(term -> {
            String compareTerm = isCaseSensitive(query) ? term : term.toLowerCase();
            return value.equals(compareTerm);
        });
    }

    private static boolean matchesNotEquals(StringQuery query, String value) {
        if (query.notEquals() == null || query.notEquals().isEmpty()) {
            return true;
        }

        return query.notEquals().stream().noneMatch(term -> {
            String compareTerm = isCaseSensitive(query) ? term : term.toLowerCase();
            return value.equals(compareTerm);
        });
    }

    private static boolean matchesIn(StringQuery query, String value) {
        if (query.in() == null || query.in().isEmpty()) {
            return true;
        }

        return query.in().stream().anyMatch(term -> {
            String compareTerm = isCaseSensitive(query) ? term : term.toLowerCase();
            return value.equals(compareTerm);
        });
    }

    private static boolean matchesNotIn(StringQuery query, String value) {
        if (query.notIn() == null || query.notIn().isEmpty()) {
            return true;
        }

        return query.notIn().stream().noneMatch(term -> {
            String compareTerm = isCaseSensitive(query) ? term : term.toLowerCase();
            return value.equals(compareTerm);
        });
    }

    private static boolean containsRegex(StringQuery query, String value) {
        if (query.regex() == null || query.regex().isEmpty()) {
            return true;
        }
        return query.regex().stream().anyMatch(pattern -> {
            try {
                return Pattern.compile(pattern).matcher(value).find();
            } catch (Exception e) {
                return false;
            }
        });
    }

    private static boolean notContainsRegex(StringQuery query, String value) {
        if (query.notRegex() == null || query.notRegex().isEmpty()) {
            return true;
        }
        return query.notRegex().stream().noneMatch(pattern -> {
            try {
                return Pattern.compile(pattern).matcher(value).find();
            } catch (Exception e) {
                return false;
            }
        });
    }
}
