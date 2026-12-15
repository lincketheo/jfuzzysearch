
package io.github.lincketheo.jfuzzysearch.stringfilter.compiler;

import io.github.lincketheo.jfuzzysearch.models.StringQuery;

public class StringQueryCompiler {
    public static StringQuery compile(String queryString) {
        if (queryString == null || queryString.isBlank()) {
            return StringQuery.builder().build();
        }

        Parser parser = new Parser(queryString);
        return parser.parse();
    }

    public static void main(String[] args) {
        String text = """
            john smith +administrator -guest -test "System User" -"Guest Account" admin* user* *@gmail.com *test* -temp* /^[A-Z][a-z]+$/ -/debug|test/
            """;

        StringQuery query = compile(text);
        System.out.println(query);
    }

    public static final String DOCS =
        """
            word     fuzzy match (typo-tolerant)
            +word    must contain substring "word"
            -word    must not contain substring "word"
            "exact"  exact match to "exact"
            word*    starts with "word"
            *word    ends with "word"
            *word*   contains "word" anywhere
            /regex/  regular expression
            
            Combine freely: foo -bar "biz"
            """;
}
