package com.campus.lostfound.matching.service;

import com.campus.lostfound.matching.dto.MatchingRule;
import com.campus.lostfound.matching.model.MatchScore;
import com.campus.lostfound.report.dto.DictionaryEntry;
import com.campus.lostfound.report.model.ItemReport;
import java.text.Normalizer;
import java.time.Duration;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class MatchScorer {
    public static final int WINDOW_DAYS = 30;
    private static final double WINDOW_MINUTES = WINDOW_DAYS * 24.0 * 60;

    public MatchScore score(
            ItemReport lost,
            ItemReport found,
            MatchingRule rule,
            Map<Long, DictionaryEntry> locations) {
        return score(lost, found, rule, locations, true);
    }

    public MatchScore score(
            ItemReport lost,
            ItemReport found,
            MatchingRule rule,
            Map<Long, DictionaryEntry> locations,
            boolean useTimeReliability) {
        double category = lost.categoryId() == found.categoryId() ? 100 : 0;
        double location = locationSimilarity(lost.locationId(), found.locationId(), locations);
        long minutes =
                Math.max(0, Duration.between(lost.occurredAt(), found.occurredAt()).toMinutes());
        double time = Math.max(0, 100 * (1 - minutes / WINDOW_MINUTES));
        double widthHours =
                Duration.between(lost.earliestOccurrence(), lost.occurredAt()).toSeconds() / 3600.0;
        double timeReliability =
                useTimeReliability ? 1 / (1 + widthHours / rule.timeDecayHours()) : 1;
        double timeWeight = timeReliability * rule.timeWeight();
        Double color = optionalSimilarity(lost.color(), found.color());
        double text =
                similarity(
                        lost.title() + " " + safe(lost.brand()) + " " + lost.description(),
                        found.title() + " " + safe(found.brand()) + " " + found.description());
        double knownWeight =
                rule.totalWeight()
                        - rule.timeWeight()
                        + timeWeight
                        - (color == null ? rule.colorWeight() : 0);
        double sum =
                category * rule.categoryWeight()
                        + location * rule.locationWeight()
                        + time * timeWeight
                        + text * rule.textWeight()
                        + (color == null ? 0 : color * rule.colorWeight());
        double total = knownWeight == 0 ? 0 : sum / knownWeight;
        return new MatchScore(
                round(total),
                round(category),
                round(location),
                round(time),
                color == null ? null : round(color),
                round(text),
                round(100 * knownWeight / rule.totalWeight()),
                timeReliability,
                minutes);
    }

    private double locationSimilarity(long left, long right, Map<Long, DictionaryEntry> locations) {
        if (left == right) return 100;
        Set<Long> leftAncestors = ancestors(left, locations);
        Set<Long> rightAncestors = ancestors(right, locations);
        if (leftAncestors.contains(right) || rightAncestors.contains(left)) return 80;
        leftAncestors.retainAll(rightAncestors);
        return leftAncestors.isEmpty() ? 0 : 55;
    }

    private Set<Long> ancestors(long id, Map<Long, DictionaryEntry> locations) {
        Set<Long> result = new HashSet<>();
        Long current = id;
        while (current != null && result.add(current)) {
            DictionaryEntry entry = locations.get(current);
            current = entry == null ? null : entry.parentId();
        }
        return result;
    }

    private Double optionalSimilarity(String a, String b) {
        if (safe(a).isBlank() || safe(b).isBlank()) return null;
        return similarity(a, b);
    }

    private double similarity(String a, String b) {
        String left = normalize(a), right = normalize(b);
        if (left.isEmpty() || right.isEmpty()) return 0;
        if (left.equals(right)) return 100;
        Set<String> aFeatures = features(left), bFeatures = features(right);
        Set<String> common = new HashSet<>(aFeatures);
        common.retainAll(bFeatures);
        return 200.0 * common.size() / (aFeatures.size() + bFeatures.size());
    }

    private Set<String> features(String value) {
        int[] chars = value.codePoints().toArray();
        Set<String> result = new HashSet<>();
        for (int i = 0; i < chars.length; i++) {
            result.add("1:" + new String(chars, i, 1));
            if (i + 1 < chars.length) result.add("2:" + new String(chars, i, 2));
        }
        return result;
    }

    private String normalize(String value) {
        return Normalizer.normalize(safe(value), Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]", "");
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
