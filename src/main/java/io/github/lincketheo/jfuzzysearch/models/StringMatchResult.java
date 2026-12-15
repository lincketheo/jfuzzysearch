package io.github.lincketheo.jfuzzysearch.models;

import io.github.lincketheo.jfuzzysearch.models.IntRange;

import java.util.ArrayList;
import java.util.List;

public record StringMatchResult(int index, String text, double score, List<IntRange> matches) {
    /**
     * Get highlighted text with matches marked
     */
    public String getHighlightedText(String startMark, String endMark) {
        if (matches.isEmpty()) {
            return text;
        }

        // Merge overlapping intervals first
        List<IntRange> merged = IntRange.mergeOverlappingRanges(matches);

        StringBuilder sb = new StringBuilder();
        int pos = 0;

        for (IntRange match : merged) {
            // Add text before match
            if (match.start() > pos) {
                sb.append(text, pos, match.start());
            }
            // Add highlighted match
            sb.append(startMark);
            sb.append(text, match.start(), match.end());
            sb.append(endMark);
            pos = match.end();
        }

        // Add remaining text
        if (pos < text.length()) {
            sb.append(text.substring(pos));
        }

        return sb.toString();
    }

    /**
     * Get alternating segments: [no-match, match, no-match, match, ...] Always starts with a no-match segment (empty
     * string "" if text starts with match)
     */
    public List<String> getSegments() {
        if (matches.isEmpty()) {
            return List.of(text);
        }

        // Merge overlapping intervals first
        List<IntRange> merged = IntRange.mergeOverlappingRanges(matches);

        List<String> segments = new ArrayList<>();
        int pos = 0;

        for (IntRange match : merged) {
            // Add no-match segment (before this match)
            if (match.start() > pos) {
                segments.add(text.substring(pos, match.start()));
            } else if (match.start() == pos && segments.isEmpty()) {
                // Text starts with a match, add empty no-match segment
                segments.add("");
            }

            // Add match segment
            segments.add(text.substring(match.start(), match.end()));
            pos = match.end();
        }

        // Add final no-match segment if there's remaining text
        if (pos < text.length()) {
            segments.add(text.substring(pos));
        } else if (pos == text.length() && !segments.isEmpty()) {
            // Text ends with a match, add empty no-match segment
            segments.add("");
        }

        return segments;
    }

    @Override
    public String toString() {
        return getHighlightedText("|", "|") + " " + score;
    }
}
