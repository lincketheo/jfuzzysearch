
package io.github.lincketheo.jfuzzysearch.models;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Represents a span of matched characters in the text
 *
 * @param start Inclusive
 * @param end   Exclusive
 */
public record IntRange(int start, int end) {

    /**
     * Merge overlapping or adjacent ranges
     */
    public static List<IntRange> mergeOverlappingRanges(List<IntRange> ranges) {
        if (ranges.isEmpty()) return ranges;

        // Sort by start position
        List<IntRange> sorted = new ArrayList<>(ranges);
        sorted.sort(Comparator.comparingInt(IntRange::start));

        List<IntRange> merged = new ArrayList<>();
        IntRange current = sorted.get(0);

        for (int i = 1; i < sorted.size(); i++) {
            IntRange next = sorted.get(i);

            // Check if overlapping or adjacent
            if (next.start() <= current.end()) {
                // Merge: extend current range to include next
                current = new IntRange(current.start(), Math.max(current.end(), next.end()));
            } else {
                // No overlap: save current and start new range
                merged.add(current);
                current = next;
            }
        }

        // Add the last range
        merged.add(current);

        return merged;
    }

    @Override
    public String toString() {
        return String.format("[%d:%d]", start, end);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof IntRange that)) return false;
        return start == that.start && end == that.end;
    }
}
