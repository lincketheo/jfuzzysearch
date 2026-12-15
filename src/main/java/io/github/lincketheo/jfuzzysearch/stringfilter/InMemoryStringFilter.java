
package io.github.lincketheo.jfuzzysearch.stringfilter;

import io.github.lincketheo.jfuzzysearch.models.StringQuery;
import io.github.lincketheo.jfuzzysearch.stringfilter.compiler.StringQueryCompiler;

import java.util.List;
import java.util.function.Function;

/**
 * A way to filter things that generate to strings in memory
 */
public abstract class InMemoryStringFilter<T> {
    protected final Function<T, String> mGetFilterText;

    public InMemoryStringFilter(Function<T, String> getFilterText) {
        mGetFilterText = getFilterText;
    }

    public abstract void setEntries(List<T> entries);

    public abstract List<T> getEntries(StringQuery query);

    public List<T> getEntries(String query) {
        return getEntries(StringQueryCompiler.compile(query));
    }
}
