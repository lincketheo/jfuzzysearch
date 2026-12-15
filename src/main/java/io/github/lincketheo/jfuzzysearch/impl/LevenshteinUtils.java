package io.github.lincketheo.jfuzzysearch.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Utilities for Levenshtein and Damerau-Levenshtein distance computation. Returns raw edit distances (not normalized).
 */
public class LevenshteinUtils {

    /**
     * Compute raw Levenshtein distance (allows insertions, deletions, substitutions)
     */
    public static int computeDistance(String s1, String s2) {
        int[][] dp = buildDistanceMatrix(s1, s2);
        return dp[s1.length()][s2.length()];
    }

    /**
     * Compute raw Damerau-Levenshtein distance (also allows transpositions)
     */
    public static int computeDamerauDistance(String s1, String s2) {
        int[][] dp = buildDamerauDistanceMatrix(s1, s2);
        return dp[s1.length()][s2.length()];
    }

    /**
     * Build the DP matrix for Levenshtein distance
     */
    public static int[][] buildDistanceMatrix(String s1, String s2) {
        int[][] dp = new int[s1.length() + 1][s2.length() + 1];

        for (int i = 0; i <= s1.length(); i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= s2.length(); j++) {
            dp[0][j] = j;
        }

        for (int i = 1; i <= s1.length(); i++) {
            for (int j = 1; j <= s2.length(); j++) {
                int cost = s1.charAt(i - 1) == s2.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(
                    Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                );
            }
        }

        return dp;
    }

    /**
     * Build the DP matrix for Damerau-Levenshtein distance. Includes transposition cost (swap adjacent characters).
     */
    public static int[][] buildDamerauDistanceMatrix(String s1, String s2) {
        int[][] dp = new int[s1.length() + 1][s2.length() + 1];

        for (int i = 0; i <= s1.length(); i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= s2.length(); j++) {
            dp[0][j] = j;
        }

        for (int i = 1; i <= s1.length(); i++) {
            for (int j = 1; j <= s2.length(); j++) {
                int cost = s1.charAt(i - 1) == s2.charAt(j - 1) ? 0 : 1;

                dp[i][j] = Math.min(
                    Math.min(
                        dp[i - 1][j] + 1,      // Deletion
                        dp[i][j - 1] + 1       // Insertion
                    ),
                    dp[i - 1][j - 1] + cost    // Substitution
                );

                // Transposition: check if we can swap adjacent characters
                if (i > 1 && j > 1 &&
                    s1.charAt(i - 1) == s2.charAt(j - 2) &&
                    s1.charAt(i - 2) == s2.charAt(j - 1)) {
                    dp[i][j] = Math.min(
                        dp[i][j],
                        dp[i - 2][j - 2] + 1   // Transposition
                    );
                }
            }
        }

        return dp;
    }

    /**
     * Backtrack through standard Levenshtein DP matrix to find aligned positions. Returns raw distance and matched
     * indices.
     */
    public static AlignmentResult backtrack(String s1, String s2, int[][] dp) {
        List<Integer> s1Indices = new ArrayList<>();
        List<Integer> s2Indices = new ArrayList<>();

        int i = s1.length();
        int j = s2.length();

        while (i > 0 && j > 0) {
            int cost = s1.charAt(i - 1) == s2.charAt(j - 1) ? 0 : 1;

            if (dp[i][j] == dp[i - 1][j - 1] + cost) {
                // Match or substitution
                if (cost == 0) {
                    s1Indices.add(i - 1);
                    s2Indices.add(j - 1);
                }
                i--;
                j--;
            } else if (dp[i][j] == dp[i - 1][j] + 1) {
                // Deletion from s1
                i--;
            } else {
                // Insertion to s1
                j--;
            }
        }

        Collections.reverse(s1Indices);
        Collections.reverse(s2Indices);

        return new AlignmentResult(dp[s1.length()][s2.length()], s1Indices, s2Indices);
    }

    /**
     * Backtrack through Damerau-Levenshtein DP matrix to find aligned positions. Handles transpositions in addition to
     * standard operations.
     */
    public static AlignmentResult backtrackDamerau(String s1, String s2, int[][] dp) {
        List<Integer> s1Indices = new ArrayList<>();
        List<Integer> s2Indices = new ArrayList<>();

        int i = s1.length();
        int j = s2.length();

        while (i > 0 && j > 0) {
            int cost = s1.charAt(i - 1) == s2.charAt(j - 1) ? 0 : 1;

            // Check for transposition first
            if (i > 1 && j > 1 &&
                s1.charAt(i - 1) == s2.charAt(j - 2) &&
                s1.charAt(i - 2) == s2.charAt(j - 1) &&
                dp[i][j] == dp[i - 2][j - 2] + 1) {
                // Transposition: both characters matched (in swapped positions)
                s1Indices.add(i - 1);
                s1Indices.add(i - 2);
                s2Indices.add(j - 1);
                s2Indices.add(j - 2);
                i -= 2;
                j -= 2;
            } else if (dp[i][j] == dp[i - 1][j - 1] + cost) {
                // Match or substitution
                if (cost == 0) {
                    s1Indices.add(i - 1);
                    s2Indices.add(j - 1);
                }
                i--;
                j--;
            } else if (dp[i][j] == dp[i - 1][j] + 1) {
                // Deletion from s1
                i--;
            } else {
                // Insertion to s1
                j--;
            }
        }

        Collections.reverse(s1Indices);
        Collections.reverse(s2Indices);

        return new AlignmentResult(dp[s1.length()][s2.length()], s1Indices, s2Indices);
    }

    /**
     * Result of alignment with raw distance
     *
     * @param distance Raw Levenshtein or Damerau-Levenshtein distance
     */
    public record AlignmentResult(int distance, List<Integer> s1Indices, List<Integer> s2Indices) {
    }
}