jfuzzysearch
============

N-gram fuzzy search with match highlighting, plus an in-memory string
filter with a small query language. No runtime dependencies. Java 21+.

## Dependency

Published to GitHub Packages. Reading from GitHub Packages needs a GitHub
token with `read:packages`, even for public packages.

```groovy
repositories {
    maven {
        url = uri('https://maven.pkg.github.com/lincketheo/jfuzzysearch')
        credentials {
            username = findProperty('gpr.user') ?: System.getenv('GITHUB_ACTOR')
            password = findProperty('gpr.key') ?: System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    implementation 'io.github.lincketheo:jfuzzysearch:0.1.0'
}
```

## Fuzzy search

```java
import io.github.lincketheo.jfuzzysearch.FuzzySearcher;
import io.github.lincketheo.jfuzzysearch.impl.NGramFuzzySearcher;
import io.github.lincketheo.jfuzzysearch.models.StringMatchResult;

FuzzySearcher searcher = new NGramFuzzySearcher(); // Levenshtein, trigrams

searcher.addDocument("hello world");
searcher.addDocument("yellow bird");

for (StringMatchResult r : searcher.search("helo")) {
    r.index();                         // insertion order of the document
    r.text();                          // original document
    r.score();                         // 0.0 - 1.0, results sorted best first
    r.matches();                       // List<IntRange> of matched chars
    r.getHighlightedText("[", "]");    // "[he]l[l]o w[o]rld"
    r.getSegments();                   // [no-match, match, no-match, ...]
}
```

- Matching is case-insensitive.
- A multi-word query only returns documents that match every word.
- An empty query returns all documents with score 1.

Custom configuration:

```java
new NGramFuzzySearcher(
    new LevenshteinStringDistance(), // any StringDistance implementation
    0,                               // minSimilarity (currently unused)
    3                                // n-gram size
);
```

Implement `StringDistance` to plug in another similarity metric.

## String filter

Filter a list of objects by a text query.

```java
import io.github.lincketheo.jfuzzysearch.impl.NGramFuzzySearcher;
import io.github.lincketheo.jfuzzysearch.stringfilter.InMemoryStringFilter;
import io.github.lincketheo.jfuzzysearch.stringfilter.impl.FuzzyInMemoryStringFilter;

InMemoryStringFilter<Person> filter =
    new FuzzyInMemoryStringFilter<>(NGramFuzzySearcher::new, Person::name);

filter.setEntries(people);                       // rebuilds the index
List<Person> hits = filter.getEntries("jon -smith");
```

Query syntax (terms combine with AND):

| Query            | Meaning               |
|------------------|-----------------------|
| `jon`            | fuzzy match           |
| `+foo`           | contains              |
| `-foo`           | does not contain      |
| `"foo bar"`      | quoted phrase         |
| `foo*`, `*.com`  | wildcard              |
| `/^[A-Z]/`       | regex                 |
| `-/debug/`       | does not match regex  |

`FuzzyInMemoryStringFilter` is thread safe.

## Publishing

Create a GitHub release with tag `vX.Y.Z`. The `Publish` workflow
publishes version `X.Y.Z` to GitHub Packages.
