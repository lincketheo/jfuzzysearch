package com.theolincke.jfuzzysearch.stringfilter.compiler;

enum TokenType {
    PLUS,
    MINUS,
    QUOTED_STRING, // "..."
    REGEX, // /.../
    STAR,
    WORD,
    DELIM,
    EOF
}
