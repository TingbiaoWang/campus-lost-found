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
        int version) {
    public static MatchingRule defaults(String category) {
        if (category.contains("证件") || category.contains("电子"))
            return new MatchingRule(20, 15, 15, 10, 40, 65, 0);
        if (category.contains("衣物")) return new MatchingRule(20, 20, 15, 25, 20, 65, 0);
        return new MatchingRule(20, 20, 15, 15, 30, 65, 0);
    }

    public int totalWeight() {
        return categoryWeight + locationWeight + timeWeight + colorWeight + textWeight;
    }
}
