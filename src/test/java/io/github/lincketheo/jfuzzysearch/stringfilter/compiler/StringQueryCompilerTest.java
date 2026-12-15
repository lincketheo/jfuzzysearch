package io.github.lincketheo.jfuzzysearch.stringfilter.compiler;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import io.github.lincketheo.jfuzzysearch.models.StringQuery;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StringQueryCompilerTest {

    @ParameterizedTest
    @MethodSource("provideQueries")
    void testCompile(String input, StringQuery expected) {
        StringQuery actual = StringQueryCompiler.compile(input);
        assertEquals(expected, actual);
    }

    static Stream<Arguments> provideQueries() {
        return Stream.of(
            // Simple fuzzy
            Arguments.of(
                "biz",
                StringQuery.builder()
                    .fuzzyLike(List.of("biz"))
                    .build()
            ),

            // Multiple fuzzy
            Arguments.of(
                "biz jane bob",
                StringQuery.builder()
                    .fuzzyLike(List.of("biz", "jane", "bob"))
                    .build()
            ),

            // Explicit contains
            Arguments.of(
                "+foo",
                StringQuery.builder()
                    .contains(List.of("foo"))
                    .build()
            ),

            // Multiple contains
            Arguments.of(
                "+foo +biz +system",
                StringQuery.builder()
                    .contains(List.of("foo", "biz", "system"))
                    .build()
            ),

            // Not contains
            Arguments.of(
                "-bir",
                StringQuery.builder()
                    .notContains(List.of("bir"))
                    .build()
            ),

            // Multiple not contains
            Arguments.of(
                "-bir -test -debug",
                StringQuery.builder()
                    .notContains(List.of("bir", "test", "debug"))
                    .build()
            ),

            // Mixed operators
            Arguments.of(
                "biz +foo -bir",
                StringQuery.builder()
                    .fuzzyLike(List.of("biz"))
                    .contains(List.of("foo"))
                    .notContains(List.of("bir"))
                    .build()
            ),

            // ===== QUOTED STRINGS =====

            // Simple quote
            Arguments.of(
                "\"John Doe\"",
                StringQuery.builder()
                    .equals(List.of("John Doe"))
                    .build()
            ),

            // Multiple quoted strings
            Arguments.of(
                "\"John Doe\" \"Jane Smith\"",
                StringQuery.builder()
                    .equals(List.of("John Doe", "Jane Smith"))
                    .build()
            ),

            // Negated quoted string
            Arguments.of(
                "-\"Foo Bar\"",
                StringQuery.builder()
                    .notEquals(List.of("Foo Bar"))
                    .build()
            ),

            // Escaped quotes
            Arguments.of(
                "\"John \\\"The Boss\\\" Doe\"",
                StringQuery.builder()
                    .equals(List.of("John \"The Boss\" Doe"))
                    .build()
            ),

            // Empty quotes
            Arguments.of(
                "\"\"",
                StringQuery.builder()
                    .equals(List.of(""))
                    .build()
            ),

            // Quotes with only spaces
            Arguments.of(
                "\"   \"",
                StringQuery.builder()
                    .equals(List.of("   "))
                    .build()
            ),

            // Quotes with special chars
            Arguments.of(
                "\"biz@example.com\"",
                StringQuery.builder()
                    .equals(List.of("biz@example.com"))
                    .build()
            ),

            // Quotes with numbers
            Arguments.of(
                "\"User 123\"",
                StringQuery.builder()
                    .equals(List.of("User 123"))
                    .build()
            ),

            // ===== WILDCARDS =====

            // Prefix wildcard
            Arguments.of(
                "foo*",
                StringQuery.builder()
                    .like(List.of("foo%"))
                    .build()
            ),

            // Suffix wildcard
            Arguments.of(
                "*gmail.com",
                StringQuery.builder()
                    .like(List.of("%gmail.com"))
                    .build()
            ),

            // Both wildcards
            Arguments.of(
                "*test*",
                StringQuery.builder()
                    .like(List.of("%test%"))
                    .build()
            ),

            // Multiple wildcards
            Arguments.of(
                "foo* biz* *@gmail.com",
                StringQuery.builder()
                    .like(List.of("foo%", "biz%", "%@gmail.com"))
                    .build()
            ),

            // Negated wildcards
            Arguments.of(
                "-foo* -*test",
                StringQuery.builder()
                    .notLike(List.of("foo%", "%test"))
                    .build()
            ),

            // Standalone wildcard
            Arguments.of(
                "*",
                StringQuery.builder()
                    .like(List.of("%"))
                    .build()
            ),

            // Multiple standalone wildcards
            Arguments.of(
                "* *",
                StringQuery.builder()
                    .like(List.of("%", "%"))
                    .build()
            ),

            // Wildcard ambiguity: *foo*foo
            Arguments.of(
                "*foo*foo",
                StringQuery.builder()
                    .like(List.of("%foo%"))
                    .fuzzyLike(List.of("foo"))
                    .build()
            ),

            // Wildcard ambiguity: foo*bar
            Arguments.of(
                "foo*bar",
                StringQuery.builder()
                    .like(List.of("foo%"))
                    .fuzzyLike(List.of("bar"))
                    .build()
            ),

            // Multiple consecutive wildcards
            Arguments.of(
                "test**",
                StringQuery.builder()
                    .like(List.of("test%", "%"))
                    .build()
            ),

            // Wildcard with special chars
            Arguments.of(
                "*@gmail.com*",
                StringQuery.builder()
                    .like(List.of("%@gmail.com%"))
                    .build()
            ),

            // ===== REGEX =====

            // Simple regex
            Arguments.of(
                "/^test.*$/",
                StringQuery.builder()
                    .regex(List.of("^test.*$"))
                    .build()
            ),

            // Multiple regex
            Arguments.of(
                "/^[A-Z]/ /[0-9]+/",
                StringQuery.builder()
                    .regex(List.of("^[A-Z]", "[0-9]+"))
                    .build()
            ),

            // Negated regex
            Arguments.of(
                "-/debug/ -/test/",
                StringQuery.builder()
                    .notRegex(List.of("debug", "test"))
                    .build()
            ),

            // Regex with escapes
            Arguments.of(
                "/\\d{3}-\\d{4}/",
                StringQuery.builder()
                    .regex(List.of("\\d{3}-\\d{4}"))
                    .build()
            ),

            // Empty regex
            Arguments.of(
                "//",
                StringQuery.builder()
                    .regex(List.of(""))
                    .build()
            ),

            // Regex with quotes
            Arguments.of(
                "/\"/",
                StringQuery.builder()
                    .regex(List.of("\""))
                    .build()
            ),

            // Regex with wildcard chars
            Arguments.of(
                "/test\\*/",
                StringQuery.builder()
                    .regex(List.of("test\\*"))
                    .build()
            ),

            // ===== EDGE CASES - WHITESPACE =====

            // Empty string
            Arguments.of(
                "",
                StringQuery.builder().build()
            ),

            // Null string
            Arguments.of(
                null,
                StringQuery.builder().build()
            ),

            // Whitespace only
            Arguments.of(
                "   ",
                StringQuery.builder().build()
            ),

            // Multiple spaces between terms
            Arguments.of(
                "biz     jane     bob",
                StringQuery.builder()
                    .fuzzyLike(List.of("biz", "jane", "bob"))
                    .build()
            ),

            // Leading whitespace
            Arguments.of(
                "   biz",
                StringQuery.builder()
                    .fuzzyLike(List.of("biz"))
                    .build()
            ),

            // Trailing whitespace
            Arguments.of(
                "biz   ",
                StringQuery.builder()
                    .fuzzyLike(List.of("biz"))
                    .build()
            ),

            // Tabs and newlines
            Arguments.of(
                "biz\tjane\nbob",
                StringQuery.builder()
                    .fuzzyLike(List.of("biz", "jane", "bob"))
                    .build()
            ),

            // ===== EDGE CASES - OPERATORS =====

            // Operator without operand (trailing)
            Arguments.of(
                "biz +",
                StringQuery.builder()
                    .fuzzyLike(List.of("biz"))
                    .build()
            ),

            // Operator without operand (leading)
            Arguments.of(
                "+ biz",
                StringQuery.builder()
                    .contains(List.of("biz"))
                    .build()
            ),

            // Just operators
            Arguments.of(
                "+ - *",
                StringQuery.builder()
                    .like(List.of("%"))
                    .build()
            ),

            // Multiple operators on nothing
            Arguments.of(
                "+ - + -",
                StringQuery.builder().build()
            ),

            // ===== EDGE CASES - SPECIAL CHARACTERS =====

            // Words with numbers
            Arguments.of(
                "biz123 foo456",
                StringQuery.builder()
                    .fuzzyLike(List.of("biz123", "foo456"))
                    .build()
            ),

            // Words with underscores
            Arguments.of(
                "biz_name foo_role",
                StringQuery.builder()
                    .fuzzyLike(List.of("biz_name", "foo_role"))
                    .build()
            ),

            // Words with hyphens
            Arguments.of(
                "test-biz foo-role",
                StringQuery.builder()
                    .fuzzyLike(List.of("test-biz", "foo-role"))
                    .build()
            ),

            // Email-like patterns
            Arguments.of(
                "biz@example.com",
                StringQuery.builder()
                    .fuzzyLike(List.of("biz@example.com"))
                    .build()
            ),

            // URL-like patterns
            Arguments.of(
                "https://example.com",
                StringQuery.builder()
                    .fuzzyLike(List.of("https://example.com"))
                    .build()
            ),

            // ===== EDGE CASES - COMPLEX COMBINATIONS =====

            // Complex query
            Arguments.of(
                "biz +foo -bir \"Foo Bar\" foo* /^[A-Z]/",
                StringQuery.builder()
                    .fuzzyLike(List.of("biz"))
                    .contains(List.of("foo"))
                    .notContains(List.of("bir"))
                    .equals(List.of("Foo Bar"))
                    .like(List.of("foo%"))
                    .regex(List.of("^[A-Z]"))
                    .build()
            ),

            // Real world example
            Arguments.of(
                "biz baz +foo -bir -test \"Foo Bar\" -\"Foo Bar\" foo* biz* *@gmail.com *test* -temp* /^[A-Z][a-z]+$/ -/debug|test/",
                StringQuery.builder()
                    .fuzzyLike(List.of("biz", "baz"))
                    .contains(List.of("foo"))
                    .notContains(List.of("bir", "test"))
                    .equals(List.of("Foo Bar"))
                    .notEquals(List.of("Foo Bar"))
                    .like(List.of("foo%", "biz%", "%@gmail.com", "%test%"))
                    .notLike(List.of("temp%"))
                    .regex(List.of("^[A-Z][a-z]+$"))
                    .notRegex(List.of("debug|test"))
                    .build()
            ),

            // All features combined
            Arguments.of(
                "fuzzy1 fuzzy2 +contain1 +contain2 -notcontain1 -notcontain2 \"exact1\" \"exact2\" -\"notexact1\" wild* *card both*wild -notwild* /regex1/ -/notregex1/",
                StringQuery.builder()
                    .fuzzyLike(List.of("fuzzy1", "fuzzy2", "wild"))
                    .contains(List.of("contain1", "contain2"))
                    .notContains(List.of("notcontain1", "notcontain2"))
                    .equals(List.of("exact1", "exact2"))
                    .notEquals(List.of("notexact1"))
                    .like(List.of("wild%", "%card", "both%"))
                    .notLike(List.of("notwild%"))
                    .regex(List.of("regex1"))
                    .notRegex(List.of("notregex1"))
                    .build()
            ),

            // Alternating operators
            Arguments.of(
                "+a -b +c -d",
                StringQuery.builder()
                    .contains(List.of("a", "c"))
                    .notContains(List.of("b", "d"))
                    .build()
            ));
    }
}