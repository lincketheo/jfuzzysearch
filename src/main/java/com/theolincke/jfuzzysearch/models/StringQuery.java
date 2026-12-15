package com.theolincke.jfuzzysearch.models;

import com.theolincke.jfuzzysearch.stringfilter.compiler.StringQueryCompiler;
import java.util.*;

public record StringQuery(
        List<String> like,
        List<String> notLike,
        List<String> contains,
        List<String> notContains,
        List<String> equals,
        List<String> notEquals,
        List<String> in,
        List<String> notIn,
        List<String> regex,
        List<String> notRegex,
        List<String> fuzzyLike,
        Boolean caseSensitive) {

    /**
     * Compile a query string such as {@code jon -smith "Jane Doe" admin* /^[A-Z]/} into a {@link StringQuery}.
     * A null or blank string gives an empty query that matches everything.
     */
    public static StringQuery compile(String query) {
        return StringQueryCompiler.compile(query);
    }

    public static StringQuery fuzzy(String[] tokens) {
        return StringQuery.builder()
                .fuzzyLike(new ArrayList<>(Arrays.asList(tokens)))
                .build();
    }

    public static StringQuery fuzzy(Set<String> values) {
        return fuzzy(values.toArray(String[]::new));
    }

    public static StringQuery fuzzy(String text) {
        return fuzzy(text.split("\\s+"));
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private List<String> like;
        private List<String> notLike;
        private List<String> contains;
        private List<String> notContains;
        private List<String> equals;
        private List<String> notEquals;
        private List<String> in;
        private List<String> notIn;
        private List<String> regex;
        private List<String> notRegex;
        private List<String> fuzzyLike;
        private Boolean caseSensitive = false;

        public Builder like(List<String> like) {
            this.like = like;
            return this;
        }

        public Builder notLike(List<String> notLike) {
            this.notLike = notLike;
            return this;
        }

        public Builder contains(List<String> contains) {
            this.contains = contains;
            return this;
        }

        public Builder notContains(List<String> notContains) {
            this.notContains = notContains;
            return this;
        }

        public Builder equals(List<String> equals) {
            this.equals = equals;
            return this;
        }

        public Builder notEquals(List<String> notEquals) {
            this.notEquals = notEquals;
            return this;
        }

        public Builder in(List<String> in) {
            this.in = in;
            return this;
        }

        public Builder notIn(List<String> notIn) {
            this.notIn = notIn;
            return this;
        }

        public Builder regex(List<String> regex) {
            this.regex = regex;
            return this;
        }

        public Builder notRegex(List<String> notRegex) {
            this.notRegex = notRegex;
            return this;
        }

        public Builder fuzzyLike(List<String> fuzzyLike) {
            this.fuzzyLike = fuzzyLike;
            return this;
        }

        public Builder fuzzyLike(String... fuzzyLike) {
            return this.fuzzyLike(Arrays.stream(fuzzyLike).toList());
        }

        public Builder caseSensitive(Boolean caseSensitive) {
            this.caseSensitive = caseSensitive;
            return this;
        }

        public StringQuery build() {
            return new StringQuery(
                    like,
                    notLike,
                    contains,
                    notContains,
                    equals,
                    notEquals,
                    in,
                    notIn,
                    regex,
                    notRegex,
                    fuzzyLike,
                    caseSensitive);
        }
    }

    public void appendToMYSQLQuery(String columnName, StringBuilder query, Queue<Object> params) {
        if (!hasAnyCondition()) {
            return; // Nothing to add
        }

        query.append(" AND (");
        boolean first = true;

        first = appendConditions(query, params, columnName, like, "LIKE", first, false);
        first = appendConditions(query, params, columnName, notLike, "NOT LIKE", first, false);
        first = appendConditions(query, params, columnName, contains, "LIKE", first, true);
        first = appendConditions(query, params, columnName, notContains, "NOT LIKE", first, true);
        first = appendConditions(query, params, columnName, equals, "=", first, false);
        first = appendConditions(query, params, columnName, notEquals, "<>", first, false);
        first = appendInCondition(query, params, columnName, in, "IN", first);
        first = appendInCondition(query, params, columnName, notIn, "NOT IN", first);
        first = appendConditions(query, params, columnName, regex, "REGEXP", first, false);
        first = appendConditions(query, params, columnName, notRegex, "NOT REGEXP", first, false);
        first = appendSoundsLike(query, params, columnName, fuzzyLike, first);

        query.append(")");
    }

    private boolean hasAnyCondition() {
        return notEmpty(like)
                || notEmpty(notLike)
                || notEmpty(contains)
                || notEmpty(notContains)
                || notEmpty(equals)
                || notEmpty(notEquals)
                || notEmpty(in)
                || notEmpty(notIn)
                || notEmpty(regex)
                || notEmpty(notRegex)
                || notEmpty(fuzzyLike);
    }

    private boolean appendConditions(
            StringBuilder query,
            Queue<Object> params,
            String columnName,
            List<String> values,
            String operator,
            boolean first,
            boolean wrapWithPercent) {
        if (values == null || values.isEmpty()) {
            return first; // Skip if null or empty
        }

        for (String value : values) {
            if (!first) query.append(" OR ");
            first = false;

            String col = getColumnWithCase(columnName);
            query.append(col).append(" ").append(operator).append(" ?");
            params.add(wrapWithPercent ? "%" + value + "%" : value);
        }
        return first;
    }

    private boolean appendInCondition(
            StringBuilder query,
            Queue<Object> params,
            String columnName,
            List<String> values,
            String operator,
            boolean first) {
        if (values == null || values.isEmpty()) {
            return first; // Skip if null or empty
        }

        if (!first) query.append(" OR ");

        String col = getColumnWithCase(columnName);
        query.append(col).append(" ").append(operator).append(" (");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) query.append(", ");
            query.append("?");
            params.add(values.get(i));
        }
        query.append(")");
        return false;
    }

    private boolean appendSoundsLike(
            StringBuilder query, Queue<Object> params, String columnName, List<String> values, boolean first) {
        if (values == null || values.isEmpty()) {
            return first; // Skip if null or empty
        }

        for (String value : values) {
            if (!first) query.append(" OR ");
            first = false;

            query.append("SOUNDEX(").append(columnName).append(") = SOUNDEX(?)");
            params.add(value);
        }
        return first;
    }

    private String getColumnWithCase(String columnName) {
        return (caseSensitive != null && caseSensitive) ? "BINARY " + columnName : columnName;
    }

    private boolean notEmpty(List<String> list) {
        return list != null && !list.isEmpty();
    }
}
