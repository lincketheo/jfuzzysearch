package com.theolincke.jfuzzysearch;

import com.theolincke.jfuzzysearch.impl.LevenshteinStringDistance;
import com.theolincke.jfuzzysearch.models.StringSimilarityResult;

/**
 * Computes string similarity metrics. All similarity values are between 0.0 and 1.0, where 1.0 means identical
 * strings.
 */
public interface StringDistance {

    /**
     * Levenshtein (edit distance) similarity, normalized to 0.0 - 1.0.
     */
    static StringDistance levenshtein() {
        return new LevenshteinStringDistance();
    }

    /**
     * Compute the similarity between two strings
     *
     * @return Similarity value between 0.0 and 1.0 (1.0 = identical)
     */
    double similarity(String s1, String s2);

    /**
     * Compute similarity with alignment information
     *
     * @return Result containing similarity and matched character positions
     */
    StringSimilarityResult similarityWithAlignment(String s1, String s2);
}
