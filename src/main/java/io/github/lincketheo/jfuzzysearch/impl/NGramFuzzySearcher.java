package io.github.lincketheo.jfuzzysearch.impl;

import io.github.lincketheo.jfuzzysearch.models.IntRange;
import io.github.lincketheo.jfuzzysearch.FuzzySearcher;
import io.github.lincketheo.jfuzzysearch.StringDistance;
import io.github.lincketheo.jfuzzysearch.models.StringMatchResult;
import io.github.lincketheo.jfuzzysearch.models.StringSimilarityResult;

import java.util.*;

/**
 * N-gram based fuzzy searcher with configurable distance metric. Handles both single-term and multi-term phrase
 * searches.
 */
public class NGramFuzzySearcher implements FuzzySearcher {
    private final int ngramSize;

    /**
     * For Document store: {"hello world", "yellow bird"}
     * <br>
     * ngramIndex: "ell" → {0, 1} "  h" → {0} ...
     */
    private final Map<String, Set<Integer>> ngramIndex;
    private final List<String> documents;
    private final StringDistance distanceMetric;

    public NGramFuzzySearcher(StringDistance distanceMetric, double minSimilarity, int ngramSize) {
        this.distanceMetric = distanceMetric;
        this.ngramSize = ngramSize;
        this.ngramIndex = new HashMap<>();
        this.documents = new ArrayList<>();
    }

    /**
     * Default uses Levenshtein Distance
     */
    public NGramFuzzySearcher() {
        this(new LevenshteinStringDistance(), 0, 3);
    }

    @Override
    public void addDocument(String doc) {
        int docId = documents.size();
        documents.add(doc);

        Set<String> ngrams = extractNgrams(doc);
        for (String ngram : ngrams) {
            ngramIndex.computeIfAbsent(ngram, k -> new HashSet<>()).add(docId);
        }
    }

    @Override
    public List<StringMatchResult> search(String query) {
        if (query.isEmpty()) {
            ArrayList<StringMatchResult> result = new ArrayList<>();
            for (int i = 0; i < documents.size(); ++i) {
                result.add(new StringMatchResult(
                    i,
                    documents.get(i),
                    1,
                    List.of(new IntRange(0, documents.get(i).length()))));
            }
            return result;
        }

        // Determine if single term or phrase
        String[] tokens = query.trim().split("\\s+");

        if (tokens.length == 1) {
            return searchSingleTerm(query);
        } else {
            return searchPhrase(tokens);
        }
    }

    /**
     * Extract n-grams from text
     */
    private Set<String> extractNgrams(String text) {
        Set<String> ngrams = new HashSet<>();
        String padded = " ".repeat(ngramSize - 1) + text.toLowerCase() + " ".repeat(ngramSize - 1);

        for (int i = 0; i <= padded.length() - ngramSize; i++) {
            ngrams.add(padded.substring(i, i + ngramSize));
        }
        return ngrams;
    }

    /**
     * Get candidate documents by n-gram overlap. Example:
     * <pre>
     * documents = {"hello world", "yellow bird"}
     * nGramIndex = {"ell" → {0, 1}, "  h" → {0}}
     *
     * Query: "hello"
     * N-grams: {"  h", " he", "hel", "ell", "llo", "lo "}
     *
     * Results:
     * 0 ("hello world")  → 6 hits (all 6 n-grams match)
     * 1 ("yellow bird")  → 2 hits (only "ell" and "llo" match)
     * </pre>
     *
     * @param query the search query string
     * @return map of document ID to n-gram hit count
     */
    private Map<Integer, Integer> getCandidates(String query) {
        Map<Integer, Integer> candidateScores = new HashMap<>();
        Set<String> queryNgrams = extractNgrams(query);

        for (String ngram : queryNgrams) {
            Set<Integer> docIds = ngramIndex.get(ngram);
            if (docIds != null) {
                for (int docId : docIds) {
                    /*
                     * I always forget what merge does so here's an example:
                     *
                     * <pre>
                     *     HashMap<String, String> capitalCities = new HashMap<String, String>();
                     *     capitalCities.put("England", "London");
                     *     capitalCities.put("Germany", "Berlin");
                     *     capitalCities.put("Norway", "Oslo");
                     *     capitalCities.put("USA", "Washington DC");
                     *
                     *     capitalCities.merge("Canada", "Ottawa", (a, b) -> a + " -> " + b);
                     *     capitalCities.merge("England", "London", (a, b) -> a + " -> " + b);
                     *     capitalCities.merge("Germany", "Berlin", (a, b) -> a + " -> " + b);
                     *
                     *     System.out.println(capitalCities);
                     *
                     *     >> {Canada=Ottawa, USA=Washington DC, Norway=Oslo, England=London -> London, Germany=Berlin -> Berlin}
                     * </pre>
                     */
                    candidateScores.merge(docId, 1, Integer::sum);
                }
            }
        }

        return candidateScores;
    }

    /**
     * Search for a single term
     */
    private List<StringMatchResult> searchSingleTerm(String query) {
        Map<Integer, Integer> candidates = getCandidates(query);
        List<StringMatchResult> results = new ArrayList<>();

        for (Map.Entry<Integer, Integer> entry : candidates.entrySet()) {
            int docId = entry.getKey();
            String doc = documents.get(docId);

            StringSimilarityResult simResult =
                distanceMetric.similarityWithAlignment(doc.toLowerCase(), query.toLowerCase());

            List<IntRange> spans = simResult.toIntRanges();
            results.add(new StringMatchResult(docId, doc, simResult.similarity(), spans));
        }

        // Sort by score (higher is better)
        results.sort(Comparator.comparingDouble(StringMatchResult::score).reversed());

        return results;
    }

    /**
     * Search for a phrase (multiple tokens)
     */
    private List<StringMatchResult> searchPhrase(String[] queryTokens) {
        // Get candidates for each token
        List<Map<Integer, Integer>> tokenCandidates = new ArrayList<>();
        for (String token : queryTokens) {
            tokenCandidates.add(getCandidates(token));
        }

        // Find documents that appear in all token candidate sets
        Set<Integer> commonDocs = null;
        for (Map<Integer, Integer> candidates : tokenCandidates) {
            if (commonDocs == null) {
                commonDocs = new HashSet<>(candidates.keySet());
            } else {
                commonDocs.retainAll(candidates.keySet());
            }
        }

        if (commonDocs == null || commonDocs.isEmpty()) {
            return Collections.emptyList();
        }

        // Compute similarities for common documents
        List<StringMatchResult> results = new ArrayList<>();

        for (int docId : commonDocs) {
            String doc = documents.get(docId).toLowerCase();
            String[] docTokens = doc.split("\\s+");

            List<StringSimilarityResult> tokenResults = new ArrayList<>();
            double totalSimilarity = 0.0;

            // Match each query token to best matching doc token
            for (String queryToken : queryTokens) {
                StringSimilarityResult best = null;
                double bestSim = 0.0;

                for (String docToken : docTokens) {
                    StringSimilarityResult result =
                        distanceMetric.similarityWithAlignment(docToken, queryToken.toLowerCase());
                    if (result.similarity() > bestSim) {
                        bestSim = result.similarity();
                        best = result;
                    }
                }

                tokenResults.add(best);
                assert best != null;
                totalSimilarity += best.similarity();
            }

            // Combine all token match spans
            List<IntRange> allSpans = new ArrayList<>();
            for (StringSimilarityResult tokenResult : tokenResults) {
                allSpans.addAll(tokenResult.toIntRanges());
            }

            // Score is average similarity per token
            double score = totalSimilarity / tokenResults.size();

            results.add(new StringMatchResult(docId, documents.get(docId), score, allSpans));
        }

        // Sort by score
        results.sort(Comparator.comparingDouble(StringMatchResult::score).reversed());

        return results;
    }

    /**
     * An example of ngram fuzzy search
     */
    public static void main(String[] args) {
        NGramFuzzySearcher searcher = new NGramFuzzySearcher();

        // Add documents
        searcher.addDocument("hello world");
        searcher.addDocument("world hello");
        searcher.addDocument("yellow bird");
        searcher.addDocument("mellow music");
        searcher.addDocument("hello darkness my old friend");

        // ngramIndex = {
        //      "  h" -> { "hello world", "hello darkness my old friend" }
        //      "llo" -> { "hello world", "yellow bird" }
        //      ...
        // }

        System.out.println("=== Single term: 'helo' ===");
        List<StringMatchResult> results = searcher.search("helo");
        for (StringMatchResult result : results) {
            System.out.println(result);
            System.out.println("  Highlighted: " + result.getHighlightedText("[", "]"));
        }

        System.out.println("\n=== Phrase: 'helo wrld' ===");
        results = searcher.search("helo wrld");
        for (StringMatchResult result : results) {
            System.out.println(result);
            System.out.println("  Highlighted: " + result.getHighlightedText("[", "]"));
        }

        System.out.println("\n=== Phrase: 'yellw brd' ===");
        results = searcher.search("yellw brd");
        for (StringMatchResult result : results) {
            System.out.println(result);
            System.out.println("  Highlighted: " + result.getHighlightedText("[", "]"));
        }
    }
}
