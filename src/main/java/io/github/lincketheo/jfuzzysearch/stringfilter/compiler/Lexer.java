
package io.github.lincketheo.jfuzzysearch.stringfilter.compiler;

/**
 * A lazy token generator for the string input query language Primary usage is `new Lexer("input").nextToken()`
 */
class Lexer {
    private final String input;
    private int pos = 0;

    Lexer(String input) {
        this.input = input == null ? "" : input;
    }

    private Token tokenInc(TokenType type, String value) {
        pos++;
        return new Token(type, value);
    }

    Token nextToken() {
        if (pos >= input.length()) {
            return new Token(TokenType.EOF, "");
        }

        char current = input.charAt(pos);

        if (Character.isWhitespace(current)) {
            return readDelim();
        }

        return switch (current) {
            case '-' -> tokenInc(TokenType.MINUS, "-");
            case '+' -> tokenInc(TokenType.PLUS, "+");
            case '*' -> tokenInc(TokenType.STAR, "*");
            case '"' -> readQuotedString();
            case '/' -> readRegex();
            default -> readWord();
        };
    }

    private Token readDelim() {
        while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) {
            pos++;
        }

        return new Token(TokenType.DELIM, " ");
    }

    private Token readQuotedString() {
        StringBuilder sb = new StringBuilder();
        pos++; // skip opening quote

        while (pos < input.length() && input.charAt(pos) != '"') {
            if (input.charAt(pos) == '\\' && pos + 1 < input.length()) {
                pos++; // skip escape char
            }
            sb.append(input.charAt(pos++));
        }

        if (pos < input.length()) {
            pos++; // skip closing quote
        }

        return new Token(TokenType.QUOTED_STRING, sb.toString());
    }

    private Token readRegex() {
        StringBuilder sb = new StringBuilder();
        pos++; // skip opening /

        while (pos < input.length() && input.charAt(pos) != '/') {
            if (input.charAt(pos) == '\\' && pos + 1 < input.length()) {
                sb.append(input.charAt(pos++)); // keep escape char for regex
            }
            sb.append(input.charAt(pos++));
        }

        if (pos < input.length()) {
            pos++; // skip closing /
        }

        return new Token(TokenType.REGEX, sb.toString());
    }

    private Token readWord() {
        StringBuilder sb = new StringBuilder();

        while (pos < input.length() && !Character.isWhitespace(input.charAt(pos))) {
            char c = input.charAt(pos);
            if (c == '*') {
                break;
            }
            sb.append(input.charAt(pos++));
        }

        String word = sb.toString();
        if (word.contains("*")) {
            return new Token(TokenType.STAR, word);
        }

        return new Token(TokenType.WORD, word);
    }
}
