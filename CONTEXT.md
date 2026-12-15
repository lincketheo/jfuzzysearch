# Known bug: wrong highlight positions for multi-word queries

## Summary

For a query with more than one word, `NGramFuzzySearcher.search` returns
`StringMatchResult.matches()` positions that are relative to the start of
each **word** in the document, not to the start of the **document**. So
highlights for every word after the first one land on the wrong characters.
Single-word queries are not affected. Scores and result order are correct.

## Reproduce

```java
var s = new NGramFuzzySearcher();
s.addDocument("hello world");
s.addDocument("big yellow bird");

for (var r : s.search("helo wrld"))
    System.out.println(r.matches() + " " + r.getHighlightedText("[", "]"));
```

| Query       | Document          | Actual `matches()`             | Actual highlight      |
|-------------|-------------------|--------------------------------|-----------------------|
| `helo wrld` | `hello world`     | `[0:2] [3:5] [0:1] [2:5]`      | `[hello] world`       |
| `yellw brd` | `big yellow bird` | `[0:4] [5:6] [0:1] [2:4]`      | `[big ]y[e]llow bird` |

Expected:

| Query       | Document          | Expected `matches()`            | Expected highlight        |
|-------------|-------------------|---------------------------------|---------------------------|
| `helo wrld` | `hello world`     | `[0:2] [3:5] [6:7] [8:11]`      | `[he]l[lo] [w]o[rld]`     |
| `yellw brd` | `big yellow bird` | `[4:8] [9:10] [11:12] [13:15]`  | `big [yell]o[w] [b]i[rd]` |

## Cause

`NGramFuzzySearcher.searchPhrase` (`src/main/java/io/github/lincketheo/jfuzzysearch/impl/NGramFuzzySearcher.java`):

```java
String[] docTokens = doc.split("\\s+");
...
for (String docToken : docTokens) {
    StringSimilarityResult result =
        distanceMetric.similarityWithAlignment(docToken, queryToken.toLowerCase());
    ...
}
...
allSpans.addAll(tokenResult.toIntRanges());   // indices are relative to docToken
```

`similarityWithAlignment` gets one document word, so its `s1Indices` start
at 0 for that word. `split` throws away where each word begins in the
document, so the code never adds that start position back.

The second example also shows that the first word is wrong when it is not
the first word of the document: `yellow` begins at position 4, but its
spans start at 0.

## Fix

Keep the start position of each document word, and add it to the spans of
the best match for that word. For example:

```java
// Find each word and where it begins
List<int[]> words = new ArrayList<>();          // {start, end}
Matcher m = Pattern.compile("\\S+").matcher(doc);
while (m.find()) words.add(new int[]{m.start(), m.end()});

// For each query token, remember the start of the best word too
int bestOffset = 0;
...
for (IntRange r : best.toIntRanges())
    allSpans.add(new IntRange(r.start() + bestOffset, r.end() + bestOffset));
```

`\S+` with `Matcher` gives the same words as `split("\\s+")`, but also gives
their positions. It also does not create an empty first word when the
document starts with whitespace, which `split` does.

## Test to add

Assert `matches()` for both examples above, and for a document with leading
and repeated whitespace (for example `"  hello   world"`). No test covers
`NGramFuzzySearcher` today.
