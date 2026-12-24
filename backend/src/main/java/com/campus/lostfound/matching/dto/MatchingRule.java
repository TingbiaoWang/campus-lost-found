package com.campus.lostfound.matching.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record MatchingRule(
        @Min(0) @Max(100) int categoryWeight,
        @Min(0) @Max(100) int locationWeight,
        @Min(0) @Max(100) int timeWeight,
        @Min(0) @Max(100) int colorWeight,
        @Min(0) @Max(100) int textWeight,
        @Min(1) @Max(100) int thresholdScore,
        @Min(1) @Max(168) int timeDecayHours,
        @Min(1) @Max(100) int priorityThreshold,
        @Min(50) @Max(100) int minPriorityCoverage,
        @Min(1) @Max(100) int minTextScore,
        @Min(1) @Max(100) int minScoreGap,
        int version) {
    public static MatchingRule defaults(String category) {
        if (category.contains("证件") || category.contains("电子")) return defaults(15, 10, 40);
        if (category.contains("衣物")) return defaults(20, 25, 20);
        return defaults(20, 15, 30);
    }

    private static MatchingRule defaults(int locationWeight, int colorWeight, int textWeight) {
        return new MatchingRule(
                20, locationWeight, 15, colorWeight, textWeight, 65, 6, 80, 75, 60, 5, 0);
    }

    public int totalWeight() {
        return categoryWeight + locationWeight + timeWeight + colorWeight + textWeight;
    }
}
