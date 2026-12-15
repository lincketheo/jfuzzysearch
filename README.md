jfuzzysearch
============

Fuzzy search with match highlighting, and a small query language for
filtering lists. Java 17+, no dependencies.

```groovy
repositories {
    maven {
        url = uri('https://maven.pkg.github.com/lincketheo/jfuzzysearch')
        credentials { // GitHub Packages needs a token with read:packages
            username = findProperty('gpr.user') ?: System.getenv('GITHUB_ACTOR')
            password = findProperty('gpr.key') ?: System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    implementation 'com.theolincke:jfuzzysearch:0.1.1'
}
```

## Fuzzy search

```java
import com.theolincke.jfuzzysearch.FuzzySearcher;

FuzzySearcher searcher = FuzzySearcher.createDefault();
searcher.addDocument("hello world");
searcher.addDocument("yellow bird");

for (var r : searcher.search("helo wrld")) {
    r.text();                       // "hello world"
    r.score();                      // 0.0 - 1.0, best first
    r.getHighlightedText("[", "]"); // "[he]l[lo] [w]o[rld]"
}
```

## Query language

A query string compiles into a `StringQuery`:

| Query        | Matches text that                  |
|--------------|------------------------------------|
| `jon`        | fuzzy matches `jon`                |
| `+foo`       | contains `foo`                     |
| `-foo`       | does not contain `foo`             |
| `"Jane Doe"` | is exactly `Jane Doe`              |
| `-"Jane"`    | is not exactly `Jane`              |
| `foo*`       | starts with `foo`                  |
| `*.com`      | ends with `.com`                   |
| `-temp*`     | does not start with `temp`         |
| `/^[A-Z]/`   | matches the regex                  |
| `-/debug/`   | does not match the regex           |

Different kinds of terms must all match. Terms of the same kind match if
any one does, so `+apple +banana` means apple *or* banana. Fuzzy words
are the exception: every word has to match. Matching ignores case,
except for regexes.

Use it to filter a list with `StringFilter`:

```java
import com.theolincke.jfuzzysearch.StringFilter;

StringFilter<Person> filter = StringFilter.create(Person::name);
filter.setEntries(people);
var hits = filter.getEntries("jon -smith");
```

Or compile it yourself:

```java
import com.theolincke.jfuzzysearch.models.StringQuery;

StringQuery q = StringQuery.compile("jon -smith admin*");
q.fuzzyLike();   // [jon]
q.notContains(); // [smith]
q.like();        // [admin%]
```

## License

Apache License 2.0. See [LICENSE](LICENSE).
