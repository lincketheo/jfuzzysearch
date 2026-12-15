package com.theolincke.jfuzzysearch.stringfilter.compiler;

import com.theolincke.jfuzzysearch.models.StringQuery;
import java.util.ArrayList;
import java.util.List;

/**
 * <pre>
 * Query     ::= Term*
 * Term      ::= Operator? Token DELIM?
 * Operator  ::= '+' | '-'
 * Token     ::= WildcardPattern | WORD | QUOTED_STRING | REGEX
 * WildcardPattern ::= STAR? WORD STAR?
 * DELIM     ::= space (whitespace separator)
 *
 * Note:
 *      Wildcard ambiguity resolved by DELIM:
 *      - "foo*bar"  -> WORD("foo") STAR WORD("bar") → foo% (wildcard), bar (fuzzy)
 *      - "foo *bar" -> WORD("foo") DELIM STAR WORD("bar") → foo (fuzzy), %bar (wildcard)
 *
 * Semantics:
 *   word          -> fuzzyLike (default, typo-tolerant)
 *   +word         -> contains (exact substring)
 *   -word         -> notContains (exclude substring)
 *   "exact"       -> equals (exact match)
 *   -"exact"      -> notEquals (not exact match)
 *   word*         -> like 'word%' (prefix wildcard)
 *   *word         -> like '%word' (suffix wildcard)
 *   *word*        -> like '%word%' (contains wildcard)
 *   -word*        -> notLike (negated wildcard)
 *   /regex/       -> regex (regular expression)
 *   -/regex/      -> notRegex (not regular expression)
 * </pre>
 */
class Parser {
    private final Lexer lexer;
    private Token currentToken;

    private final List<String> like = new ArrayList<>();
    private final List<String> notLike = new ArrayList<>();
    private final List<String> contains = new ArrayList<>();
    private final List<String> notContains = new ArrayList<>();
    private final List<String> equals = new ArrayList<>();
    private final List<String> notEquals = new ArrayList<>();
    private final List<String> regex = new ArrayList<>();
    private final List<String> notRegex = new ArrayList<>();
    private final List<String> fuzzyLike = new ArrayList<>();

    Parser(String input) {
        this.lexer = new Lexer(input);
        this.currentToken = lexer.nextToken();
    }

    StringQuery parse() {
        parseQuery();

        return StringQuery.builder()
                .like(like.isEmpty() ? null : like)
                .notLike(notLike.isEmpty() ? null : notLike)
                .contains(contains.isEmpty() ? null : contains)
                .notContains(notContains.isEmpty() ? null : notContains)
                .equals(equals.isEmpty() ? null : equals)
                .notEquals(notEquals.isEmpty() ? null : notEquals)
                .in(null)
                .notIn(null)
                .regex(regex.isEmpty() ? null : regex)
                .notRegex(notRegex.isEmpty() ? null : notRegex)
                .fuzzyLike(fuzzyLike.isEmpty() ? null : fuzzyLike)
                .caseSensitive(false)
                .build();
    }

    // Query ::= Term*
    private void parseQuery() {
        skipDelim(); // Skip leading delimiters
        while (currentToken.type() != TokenType.EOF) {
            parseTerm();
            skipDelim(); // Skip delimiters between terms
        }
    }

    // Term ::= Operator? Token
    private void parseTerm() {
        if (currentToken.type() == TokenType.PLUS) {
            parsePlus();
        } else if (currentToken.type() == TokenType.MINUS) {
            parseMinus();
        } else {
            parseDefault();
        }
    }

    // +Token -> contains
    private void parsePlus() {
        advance(); // consume +
        skipDelim(); // Skip delimiter after +

        if (currentToken.type() == TokenType.WORD || currentToken.type() == TokenType.STAR) {
            WildcardResult result = parseWildcardOrWord();
            if (!result.hasWildcard) {
                contains.add(result.pattern);
            }
            // Note: +word* doesn't make sense, treat as +word
        } else {
            advance(); // skip unexpected token
        }
    }

    // -Token -> not*
    private void parseMinus() {
        advance(); // consume -
        skipDelim(); // Skip delimiter after -

        if (currentToken.type() == TokenType.QUOTED_STRING) {
            notEquals.add(parseQuotedString());
        } else if (currentToken.type() == TokenType.REGEX) {
            notRegex.add(parseRegex());
        } else if (currentToken.type() == TokenType.WORD || currentToken.type() == TokenType.STAR) {
            WildcardResult result = parseWildcardOrWord();
            if (result.hasWildcard) {
                notLike.add(result.pattern);
            } else {
                notContains.add(result.pattern);
            }
        } else {
            advance(); // skip unexpected token
        }
    }

    // Token (no operator) -> default behavior
    private void parseDefault() {
        if (currentToken.type() == TokenType.QUOTED_STRING) {
            equals.add(parseQuotedString());
        } else if (currentToken.type() == TokenType.REGEX) {
            regex.add(parseRegex());
        } else if (currentToken.type() == TokenType.WORD || currentToken.type() == TokenType.STAR) {
            WildcardResult result = parseWildcardOrWord();
            if (result.hasWildcard) {
                like.add(result.pattern);
            } else {
                fuzzyLike.add(result.pattern);
            }
        } else {
            advance(); // skip unexpected token
        }
    }

    // QUOTED_STRING
    private String parseQuotedString() {
        String value = currentToken.value();
        advance();
        return value;
    }

    // REGEX
    private String parseRegex() {
        String value = currentToken.value();
        advance();
        return value;
    }

    // WildcardPattern ::= STAR? WORD STAR?
    // Note: Does NOT consume DELIM - wildcard parsing stops at delimiter
    private WildcardResult parseWildcardOrWord() {
        StringBuilder pattern = new StringBuilder();
        boolean hasWildcard = false;

        // Leading STAR?
        if (currentToken.type() == TokenType.STAR) {
            pattern.append("%");
            hasWildcard = true;
            advance();
        }

        // WORD
        if (currentToken.type() == TokenType.WORD) {
            pattern.append(currentToken.value());
            advance();

            // Trailing STAR? (only if not followed by DELIM)
            if (currentToken.type() == TokenType.STAR) {
                pattern.append("%");
                hasWildcard = true;
                advance();
            }
        }

        return new WildcardResult(pattern.toString(), hasWildcard);
    }

    // Skip delimiter tokens
    private void skipDelim() {
        while (currentToken.type() == TokenType.DELIM) {
            advance();
        }
    }

    private void advance() {
        currentToken = lexer.nextToken();
    }

    private record WildcardResult(String pattern, boolean hasWildcard) {}
}
