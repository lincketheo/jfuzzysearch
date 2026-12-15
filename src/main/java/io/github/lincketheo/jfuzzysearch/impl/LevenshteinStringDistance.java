package io.github.lincketheo.jfuzzysearch.impl;


import io.github.lincketheo.jfuzzysearch.impl.LevenshteinUtils;
import io.github.lincketheo.jfuzzysearch.StringDistance;
import io.github.lincketheo.jfuzzysearch.models.StringSimilarityResult;

/**
 * Levenshtein similarity implementation that normalizes to 0.0-1.0 range. Uses LevenshteinUtils for computation, then
 * normalizes results.
 */
public class LevenshteinStringDistance implements StringDistance {

    @Override
    public double similarity(String s1, String s2) {
        if (s1.isEmpty() && s2.isEmpty()) {
            return 1.0;
        }
        if (s1.isEmpty() || s2.isEmpty()) {
            return 0.0;
        }

        int distance = LevenshteinUtils.computeDistance(s1, s2);
        int maxLen = Math.max(s1.length(), s2.length());

        return 1.0 - ((double) distance / maxLen);
    }

    @Override
    public StringSimilarityResult similarityWithAlignment(String s1, String s2) {
        int[][] dp = LevenshteinUtils.buildDistanceMatrix(s1, s2);
        LevenshteinUtils.AlignmentResult alignment = LevenshteinUtils.backtrack(s1, s2, dp);

        // Normalize distance to similarity (0.0 to 1.0)
        int maxLen = Math.max(s1.length(), s2.length());
        double similarity = maxLen == 0 ? 1.0 : 1.0 - ((double) alignment.distance() / maxLen);

        return new StringSimilarityResult(similarity, alignment.s1Indices(), alignment.s2Indices());
    }
}