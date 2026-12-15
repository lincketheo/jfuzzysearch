package com.theolincke.jfuzzysearch.models;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class StringQueryTest {

    @ParameterizedTest
    @MethodSource("provideStringQueries")
    void testAppendToQuery(StringQuery query, String expectedSql, List<Object> expectedParams) {
        StringBuilder sql = new StringBuilder("SELECT * FROM table WHERE 1=1");
        Queue<Object> params = new LinkedList<>();

        query.appendToMYSQLQuery("name", sql, params);

        String actualNormalized = normalizeSql(sql.toString());
        String expectedNormalized = normalizeSql("SELECT * FROM table WHERE 1=1" + expectedSql);

        assertEquals(expectedNormalized, actualNormalized, "SQL mismatch");
        assertEquals(expectedParams, List.copyOf(params), "Parameters mismatch");
    }

    private String normalizeSql(String sql) {
        return sql.toLowerCase().replaceAll("\\s+", " ").trim();
    }

    static Stream<Arguments> provideStringQueries() {
        return Stream.of(
                // Empty query
                Arguments.of(StringQuery.builder().build(), "", List.of()),

                // Single like pattern
                Arguments.of(
                        StringQuery.builder().like(List.of("admin%")).build(), " AND (name LIKE ?)", List.of("admin%")),

                // Multiple like patterns
                Arguments.of(
                        StringQuery.builder().like(List.of("admin%", "user%")).build(),
                        " AND (name LIKE ? OR name LIKE ?)",
                        List.of("admin%", "user%")),

                // Three like patterns
                Arguments.of(
                        StringQuery.builder()
                                .like(List.of("admin%", "user%", "test%"))
                                .build(),
                        " AND (name LIKE ? OR name LIKE ? OR name LIKE ?)",
                        List.of("admin%", "user%", "test%")),

                // Single not like
                Arguments.of(
                        StringQuery.builder().notLike(List.of("temp%")).build(),
                        " AND (name NOT LIKE ?)",
                        List.of("temp%")),

                // Multiple not like
                Arguments.of(
                        StringQuery.builder().notLike(List.of("temp%", "%test")).build(),
                        " AND (name NOT LIKE ? OR name NOT LIKE ?)",
                        List.of("temp%", "%test")),

                // Single contains
                Arguments.of(
                        StringQuery.builder().contains(List.of("admin")).build(),
                        " AND (name LIKE ?)",
                        List.of("%admin%")),

                // Multiple contains
                Arguments.of(
                        StringQuery.builder().contains(List.of("admin", "user")).build(),
                        " AND (name LIKE ? OR name LIKE ?)",
                        List.of("%admin%", "%user%")),

                // Single not contains
                Arguments.of(
                        StringQuery.builder().notContains(List.of("guest")).build(),
                        " AND (name NOT LIKE ?)",
                        List.of("%guest%")),

                // Multiple not contains
                Arguments.of(
                        StringQuery.builder()
                                .notContains(List.of("guest", "temp"))
                                .build(),
                        " AND (name NOT LIKE ? OR name NOT LIKE ?)",
                        List.of("%guest%", "%temp%")),

                // Single equals
                Arguments.of(
                        StringQuery.builder().equals(List.of("admin")).build(), " AND (name = ?)", List.of("admin")),

                // Multiple equals
                Arguments.of(
                        StringQuery.builder().equals(List.of("admin", "root")).build(),
                        " AND (name = ? OR name = ?)",
                        List.of("admin", "root")),

                // Single not equals
                Arguments.of(
                        StringQuery.builder().notEquals(List.of("anonymous")).build(),
                        " AND (name <> ?)",
                        List.of("anonymous")),

                // Multiple not equals
                Arguments.of(
                        StringQuery.builder()
                                .notEquals(List.of("anonymous", "guest"))
                                .build(),
                        " AND (name <> ? OR name <> ?)",
                        List.of("anonymous", "guest")),

                // Single in
                Arguments.of(StringQuery.builder().in(List.of("FOO")).build(), " AND (name IN (?))", List.of("FOO")),

                // Multiple in
                Arguments.of(
                        StringQuery.builder().in(List.of("FOO", "BAR", "BIZ")).build(),
                        " AND (name IN (?, ?, ?))",
                        List.of("FOO", "BAR", "BIZ")),

                // Single not in
                Arguments.of(
                        StringQuery.builder().notIn(List.of("DELETED")).build(),
                        " AND (name NOT IN (?))",
                        List.of("DELETED")),

                // Multiple not in
                Arguments.of(
                        StringQuery.builder()
                                .notIn(List.of("DELETED", "ARCHIVED"))
                                .build(),
                        " AND (name NOT IN (?, ?))",
                        List.of("DELETED", "ARCHIVED")),

                // Single regex
                Arguments.of(
                        StringQuery.builder().regex(List.of("^test.*$")).build(),
                        " AND (name REGEXP ?)",
                        List.of("^test.*$")),

                // Multiple regex
                Arguments.of(
                        StringQuery.builder()
                                .regex(List.of("^test.*$", "[0-9]+"))
                                .build(),
                        " AND (name REGEXP ? OR name REGEXP ?)",
                        List.of("^test.*$", "[0-9]+")),

                // Single not regex
                Arguments.of(
                        StringQuery.builder().notRegex(List.of("debug")).build(),
                        " AND (name NOT REGEXP ?)",
                        List.of("debug")),

                // Multiple not regex
                Arguments.of(
                        StringQuery.builder().notRegex(List.of("debug", "test")).build(),
                        " AND (name NOT REGEXP ? OR name NOT REGEXP ?)",
                        List.of("debug", "test")),

                // Single fuzzy
                Arguments.of(
                        StringQuery.builder().fuzzyLike(List.of("john")).build(),
                        " AND (SOUNDEX(name) = SOUNDEX(?))",
                        List.of("john")),

                // Multiple fuzzy
                Arguments.of(
                        StringQuery.builder().fuzzyLike(List.of("john", "jon")).build(),
                        " AND (SOUNDEX(name) = SOUNDEX(?) OR SOUNDEX(name) = SOUNDEX(?))",
                        List.of("john", "jon")),

                // Case sensitive equals
                Arguments.of(
                        StringQuery.builder()
                                .equals(List.of("Admin"))
                                .caseSensitive(true)
                                .build(),
                        " AND (BINARY name = ?)",
                        List.of("Admin")),

                // Case sensitive like
                Arguments.of(
                        StringQuery.builder()
                                .like(List.of("Admin%"))
                                .caseSensitive(true)
                                .build(),
                        " AND (BINARY name LIKE ?)",
                        List.of("Admin%")),

                // Case sensitive contains
                Arguments.of(
                        StringQuery.builder()
                                .contains(List.of("Test"))
                                .caseSensitive(true)
                                .build(),
                        " AND (BINARY name LIKE ?)",
                        List.of("%Test%")),

                // Case insensitive (default)
                Arguments.of(
                        StringQuery.builder()
                                .equals(List.of("admin"))
                                .caseSensitive(false)
                                .build(),
                        " AND (name = ?)",
                        List.of("admin")),

                // Like and not like
                Arguments.of(
                        StringQuery.builder()
                                .like(List.of("admin%"))
                                .notLike(List.of("temp%"))
                                .build(),
                        " AND (name LIKE ? OR name NOT LIKE ?)",
                        List.of("admin%", "temp%")),

                // Contains and not contains
                Arguments.of(
                        StringQuery.builder()
                                .contains(List.of("admin"))
                                .notContains(List.of("guest"))
                                .build(),
                        " AND (name LIKE ? OR name NOT LIKE ?)",
                        List.of("%admin%", "%guest%")),

                // Equals and not equals
                Arguments.of(
                        StringQuery.builder()
                                .equals(List.of("admin"))
                                .notEquals(List.of("guest"))
                                .build(),
                        " AND (name = ? OR name <> ?)",
                        List.of("admin", "guest")),

                // In and not in
                Arguments.of(
                        StringQuery.builder()
                                .in(List.of("FOO", "BAR"))
                                .notIn(List.of("BIZ"))
                                .build(),
                        " AND (name IN (?, ?) OR name NOT IN (?))",
                        List.of("FOO", "BAR", "BIZ")),

                // Multiple condition types
                Arguments.of(
                        StringQuery.builder()
                                .contains(List.of("admin"))
                                .notContains(List.of("guest"))
                                .equals(List.of("root"))
                                .build(),
                        " AND (name LIKE ? OR name NOT LIKE ? OR name = ?)",
                        List.of("%admin%", "%guest%", "root")),

                // Complex query
                Arguments.of(
                        StringQuery.builder()
                                .like(List.of("admin%"))
                                .contains(List.of("user"))
                                .notContains(List.of("guest"))
                                .equals(List.of("root"))
                                .in(List.of("FOO", "BAR"))
                                .regex(List.of("^test"))
                                .fuzzyLike(List.of("john"))
                                .build(),
                        " AND (name LIKE ? OR name LIKE ? OR name NOT LIKE ? OR name = ? OR name IN (?, ?) OR name REGEXP ? OR SOUNDEX(name) = SOUNDEX(?))",
                        List.of("admin%", "%user%", "%guest%", "root", "FOO", "BAR", "^test", "john")),

                // Empty lists (should be treated as null)
                Arguments.of(
                        StringQuery.builder()
                                .like(List.of())
                                .contains(List.of())
                                .build(),
                        "",
                        List.of()),

                // Null lists
                Arguments.of(StringQuery.builder().like(null).contains(null).build(), "", List.of()),

                // Mix of null and valid
                Arguments.of(
                        StringQuery.builder()
                                .like(null)
                                .contains(List.of("admin"))
                                .equals(null)
                                .build(),
                        " AND (name LIKE ?)",
                        List.of("%admin%")),

                // User search
                Arguments.of(
                        StringQuery.builder()
                                .contains(List.of("john"))
                                .notContains(List.of("guest", "temp"))
                                .build(),
                        " AND (name LIKE ? OR name NOT LIKE ? OR name NOT LIKE ?)",
                        List.of("%john%", "%guest%", "%temp%")),

                // Admin filter
                Arguments.of(
                        StringQuery.builder()
                                .like(List.of("admin%", "root%"))
                                .notEquals(List.of("guest"))
                                .build(),
                        " AND (name LIKE ? OR name LIKE ? OR name <> ?)",
                        List.of("admin%", "root%", "guest")),

                // Email domain filter
                Arguments.of(
                        StringQuery.builder()
                                .like(List.of("%@gmail.com", "%@yahoo.com"))
                                .notLike(List.of("%@temp.com"))
                                .build(),
                        " AND (name LIKE ? OR name LIKE ? OR name NOT LIKE ?)",
                        List.of("%@gmail.com", "%@yahoo.com", "%@temp.com")),

                // Status filter with regex
                Arguments.of(
                        StringQuery.builder()
                                .in(List.of("ACTIVE", "PENDING"))
                                .notIn(List.of("DELETED"))
                                .regex(List.of("^[A-Z]+$"))
                                .build(),
                        " AND (name IN (?, ?) OR name NOT IN (?) OR name REGEXP ?)",
                        List.of("ACTIVE", "PENDING", "DELETED", "^[A-Z]+$")),

                // Fuzzy name search
                Arguments.of(
                        StringQuery.builder()
                                .fuzzyLike(List.of("john", "jon", "joan"))
                                .build(),
                        " AND (SOUNDEX(name) = SOUNDEX(?) OR SOUNDEX(name) = SOUNDEX(?) OR SOUNDEX(name) = SOUNDEX(?))",
                        List.of("john", "jon", "joan")),

                // All condition types combined
                Arguments.of(
                        StringQuery.builder()
                                .like(List.of("admin%"))
                                .notLike(List.of("temp%"))
                                .contains(List.of("user"))
                                .notContains(List.of("guest"))
                                .equals(List.of("root"))
                                .notEquals(List.of("anonymous"))
                                .in(List.of("FOO", "BAR"))
                                .notIn(List.of("BIZ"))
                                .regex(List.of("^test"))
                                .notRegex(List.of("debug"))
                                .fuzzyLike(List.of("john"))
                                .caseSensitive(false)
                                .build(),
                        " AND (name LIKE ? OR name NOT LIKE ? OR name LIKE ? OR name NOT LIKE ? OR name = ? OR name <> ? OR name IN (?, ?) OR name NOT IN (?) OR name REGEXP ? OR name NOT REGEXP ? OR SOUNDEX(name) = SOUNDEX(?))",
                        List.of(
                                "admin%",
                                "temp%",
                                "%user%",
                                "%guest%",
                                "root",
                                "anonymous",
                                "FOO",
                                "BAR",
                                "BIZ",
                                "^test",
                                "debug",
                                "john")));
    }
}
