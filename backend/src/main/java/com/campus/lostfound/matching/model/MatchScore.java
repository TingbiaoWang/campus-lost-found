package com.campus.lostfound.matching.model;

public record MatchScore(
        double total,
        double category,
        double location,
        double time,
        Double color,
        double text,
        double coverage,
        double timeReliability,
        long timeGapMinutes) {}
