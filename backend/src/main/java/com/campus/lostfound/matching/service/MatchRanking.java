package com.campus.lostfound.matching.service;

import com.campus.lostfound.matching.dto.MatchingRule;
import com.campus.lostfound.matching.model.MatchScore;
import com.campus.lostfound.matching.model.RecommendationLevel;
import com.campus.lostfound.matching.model.RecommendationReason;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

public final class MatchRanking {
    private MatchRanking() {}

    public record Candidate(long foundId, MatchScore score) {}

    public record Recommendation(Candidate candidate, RecommendationReason reason) {
        public RecommendationLevel level() {
            return reason == RecommendationReason.SUFFICIENT_EVIDENCE
                    ? RecommendationLevel.PRIORITY
                    : RecommendationLevel.CANDIDATE;
        }
    }

    public static List<Recommendation> rank(List<Candidate> candidates, MatchingRule rule) {
        List<Candidate> visible =
                candidates.stream()
                        .filter(candidate -> visible(candidate.score(), rule))
                        .sorted(
                                Comparator.comparingDouble((Candidate c) -> c.score().total())
                                        .reversed()
                                        .thenComparingLong(Candidate::foundId))
                        .toList();
        return IntStream.range(0, visible.size())
                .mapToObj(
                        index ->
                                new Recommendation(
                                        visible.get(index),
                                        index == 0
                                                ? firstReason(visible, rule)
                                                : RecommendationReason.LOWER_RANK))
                .toList();
    }

    private static boolean visible(MatchScore score, MatchingRule rule) {
        return score.total() >= rule.thresholdScore() && score.coverage() >= 50;
    }

    private static RecommendationReason firstReason(List<Candidate> candidates, MatchingRule rule) {
        MatchScore first = candidates.get(0).score();
        if (first.total() < rule.priorityThreshold())
            return RecommendationReason.SCORE_BELOW_PRIORITY;
        if (first.coverage() < rule.minPriorityCoverage()) return RecommendationReason.LOW_COVERAGE;
        if (first.text() < rule.minTextScore()) return RecommendationReason.LOW_TEXT_SCORE;
        if (candidates.size() > 1
                && Math.round(100 * (first.total() - candidates.get(1).score().total()))
                        < 100L * rule.minScoreGap()) return RecommendationReason.CLOSE_SCORES;
        return RecommendationReason.SUFFICIENT_EVIDENCE;
    }
}
