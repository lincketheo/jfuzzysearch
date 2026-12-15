
package io.github.lincketheo.jfuzzysearch.stringfilter.compiler;

enum TokenType {
    PLUS,
    MINUS,
    QUOTED_STRING,   // "..."
    REGEX,           // /.../
    STAR,
    WORD,
    DELIM,
    EOF
}
