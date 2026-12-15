package io.github.lincketheo.jfuzzysearch.models;

import io.github.lincketheo.jfuzzysearch.models.IntRange;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Result of similarity computation with alignment
 *
 * @param similarity 0.0 to 1.0, where 1.0 = identical
 * @param s1Indices Indices in s1 that matched
 * @param s2Indices Indices in s2 that matched
 */
public record StringSimilarityResult(double similarity, List<Integer> s1Indices, List<Integer> s2Indices) {
    /**
     * Convert s1 indices to match spans
     */
    public List<IntRange> toIntRanges() {
        if (s1Indices.isEmpty()) {
            return Collections.emptyList();
        }

        List<IntRange> spans = new ArrayList<>();
        int start = s1Indices.get(0);
        int prev = start;

        for (int i = 1; i < s1Indices.size(); i++) {
            int curr = s1Indices.get(i);
            if (curr != prev + 1) {
                // Gap detected, close current span
                spans.add(new IntRange(start, prev + 1));
                start = curr;
            }
            prev = curr;
        }

        // Add final span
        spans.add(new IntRange(start, prev + 1));
        return spans;
    }
}
