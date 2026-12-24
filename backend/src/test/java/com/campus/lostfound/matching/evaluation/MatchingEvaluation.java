package com.campus.lostfound.matching.evaluation;

import com.campus.lostfound.matching.dto.MatchingRule;
import com.campus.lostfound.matching.model.RecommendationLevel;
import com.campus.lostfound.matching.service.MatchRanking;
import com.campus.lostfound.matching.service.MatchRanking.Candidate;
import com.campus.lostfound.matching.service.MatchScorer;
import com.campus.lostfound.report.dto.DictionaryEntry;
import com.campus.lostfound.report.model.DictionaryType;
import com.campus.lostfound.report.model.ItemReport;
import com.campus.lostfound.report.model.ReportStatus;
import com.campus.lostfound.report.model.ReportType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Offline comparison using the production scorer and ranking policy. No database access. */
public final class MatchingEvaluation {
    private static final MatchScorer SCORER = new MatchScorer();

    private MatchingEvaluation() {}

    private enum Method {
        A_POINT,
        B_INTERVAL,
        C_RELIABILITY,
        D_PRIORITY
    }

    private record Row(String split, String scenario, ItemReport report, Long expectedFoundId) {}

    private record Outcome(
            int candidates,
            boolean hasTruth,
            boolean recalled,
            int rank,
            int alerts,
            int correctAlerts) {}

    private static final class Metrics {
        private int queries;
        private int positives;
        private int recalled;
        private final int[] hits = new int[3];
        private double reciprocalRanks;
        private int alerts;
        private int correctAlerts;
        private int alertedNegatives;
        private long candidates;

        void add(Outcome outcome) {
            queries++;
            candidates += outcome.candidates();
            alerts += outcome.alerts();
            correctAlerts += outcome.correctAlerts();
            if (outcome.hasTruth()) {
                positives++;
                if (outcome.recalled()) recalled++;
                int rank = outcome.rank();
                if (rank > 0) {
                    if (rank == 1) hits[0]++;
                    if (rank <= 3) hits[1]++;
                    if (rank <= 5) hits[2]++;
                    reciprocalRanks += 1.0 / rank;
                }
            } else if (outcome.alerts() > 0) {
                alertedNegatives++;
            }
        }

        String csv() {
            return String.join(
                    ",",
                    String.valueOf(queries),
                    String.valueOf(positives),
                    pct(recalled, positives),
                    pct(hits[0], positives),
                    pct(hits[1], positives),
                    pct(hits[2], positives),
                    number(reciprocalRanks, positives),
                    number(candidates, queries),
                    String.valueOf(alerts),
                    pct(correctAlerts, positives),
                    pct(alerts - correctAlerts, alerts),
                    pct(alertedNegatives, queries - positives));
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 1)
            throw new IllegalArgumentException("Usage: MatchingEvaluation reports.tsv");
        Map<Long, DictionaryEntry> locations = new HashMap<>();
        List<Row> rows = readRows(Path.of(args[0]), locations);
        Map<String, List<Row>> foundBySplit = new HashMap<>();
        Map<Long, Row> foundById = new HashMap<>();
        for (Row row : rows) {
            if (row.report().type() == ReportType.FOUND) {
                foundBySplit.computeIfAbsent(row.split(), key -> new ArrayList<>()).add(row);
                foundById.put(row.report().id(), row);
            }
        }

        Map<String, Metrics> results = new TreeMap<>();
        for (Row query : rows) {
            if (query.report().type() != ReportType.LOST) continue;
            if (query.expectedFoundId() != null) {
                Row truth = foundById.get(query.expectedFoundId());
                if (truth == null || !truth.split().equals(query.split()))
                    throw new IllegalArgumentException(
                            "Missing or cross-split label for report " + query.report().id());
            }
            List<Row> corpus = foundBySplit.getOrDefault(query.split(), List.of());
            for (Method method : Method.values()) {
                Outcome outcome = evaluate(query, corpus, locations, method);
                String prefix = query.split() + "," + method + ",";
                results.computeIfAbsent(prefix + "ALL", key -> new Metrics()).add(outcome);
                results.computeIfAbsent(prefix + query.scenario(), key -> new Metrics())
                        .add(outcome);
            }
        }
        if (results.isEmpty()) throw new IllegalArgumentException("No lost reports");
        System.out.println(
                "split,method,scenario,queries,positive_queries,candidate_recall_pct,"
                        + "hit1_pct,hit3_pct,hit5_pct,mrr,mean_candidates,alerts,correct_alert_coverage_pct,"
                        + "wrong_alert_pct,no_match_false_alert_pct");
        results.forEach((label, metrics) -> System.out.println(label + "," + metrics.csv()));
    }

    private static Outcome evaluate(
            Row query, List<Row> corpus, Map<Long, DictionaryEntry> locations, Method method) {
        ItemReport lost = query.report();
        Long expected = query.expectedFoundId();
        MatchingRule rule = MatchingRule.defaults(lost.categoryName());
        boolean reliability = method == Method.C_RELIABILITY || method == Method.D_PRIORITY;
        LocalDateTime start =
                method == Method.A_POINT ? lost.occurredAt() : lost.earliestOccurrence();
        LocalDateTime end = lost.occurredAt().plusDays(MatchScorer.WINDOW_DAYS);
        List<Candidate> candidates =
                corpus.stream()
                        .map(Row::report)
                        .filter(
                                found ->
                                        found.categoryId() == lost.categoryId()
                                                && found.ownerId() != lost.ownerId())
                        .filter(
                                found ->
                                        !found.occurredAt().isBefore(start)
                                                && !found.occurredAt().isAfter(end))
                        .map(
                                found ->
                                        new Candidate(
                                                found.id(),
                                                SCORER.score(
                                                        lost, found, rule, locations, reliability)))
                        .toList();
        boolean recalled =
                expected != null && candidates.stream().anyMatch(c -> c.foundId() == expected);
        var ranked = MatchRanking.rank(candidates, rule);
        int rank = 0;
        int alerts = 0;
        int correctAlerts = 0;
        for (int index = 0; index < ranked.size(); index++) {
            var recommendation = ranked.get(index);
            boolean correct = expected != null && recommendation.candidate().foundId() == expected;
            if (correct) rank = index + 1;
            if (method != Method.D_PRIORITY
                    || recommendation.level() == RecommendationLevel.PRIORITY) {
                alerts++;
                if (correct) correctAlerts++;
            }
        }
        return new Outcome(
                candidates.size(), expected != null, recalled, rank, alerts, correctAlerts);
    }

    private static List<Row> readRows(Path path, Map<Long, DictionaryEntry> locations)
            throws IOException {
        List<Row> rows = new ArrayList<>();
        var ids = new HashSet<Long>();
        List<String> lines = Files.readAllLines(path);
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) continue;
            String[] cells = lines.get(i).split("\t", -1);
            try {
                if (cells.length != 15) throw new IllegalArgumentException("Expected 15 columns");
                if (!cells[0].matches("[a-zA-Z_]+")
                        || !cells[1].matches("[a-zA-Z_]+")
                        || "ALL".equals(cells[1]))
                    throw new IllegalArgumentException("Invalid split or scenario");
                long id = Long.parseLong(cells[2]);
                if (!ids.add(id)) throw new IllegalArgumentException("Duplicate id: " + id);
                ReportType type = ReportType.valueOf(cells[4]);
                LocalDateTime end = LocalDateTime.parse(cells[8]);
                LocalDateTime start = "-".equals(cells[9]) ? null : LocalDateTime.parse(cells[9]);
                Long truth = "-".equals(cells[14]) ? null : Long.valueOf(cells[14]);
                if (start != null
                                && (type != ReportType.LOST
                                        || !start.isBefore(end)
                                        || start.isBefore(end.minusDays(7)))
                        || type == ReportType.FOUND && truth != null)
                    throw new IllegalArgumentException("Invalid time interval or label");
                ItemReport report =
                        new ItemReport(
                                id,
                                Long.parseLong(cells[3]),
                                "",
                                type,
                                cells[12],
                                Long.parseLong(cells[5]),
                                cells[6],
                                location(cells[7], locations),
                                "",
                                end,
                                start,
                                "-".equals(cells[10]) ? null : cells[10],
                                "-".equals(cells[11]) ? null : cells[11],
                                cells[13],
                                null,
                                ReportStatus.PUBLISHED,
                                null,
                                null,
                                null);
                rows.add(new Row(cells[0], cells[1], report, truth));
            } catch (IllegalArgumentException | java.time.DateTimeException error) {
                throw new IllegalArgumentException("Invalid dataset row " + (i + 1), error);
            }
        }
        return rows;
    }

    private static long location(String path, Map<Long, DictionaryEntry> locations) {
        Long parent = null;
        for (String element : path.split("/")) {
            long id = Long.parseLong(element);
            DictionaryEntry entry =
                    new DictionaryEntry(id, DictionaryType.LOCATION, element, parent, true);
            DictionaryEntry existing = locations.putIfAbsent(id, entry);
            if (existing != null && !existing.equals(entry))
                throw new IllegalArgumentException("Conflicting location parents: " + id);
            parent = id;
        }
        if (parent == null) throw new IllegalArgumentException("Empty location");
        return parent;
    }

    private static String pct(double value, int total) {
        return number(100 * value, total);
    }

    private static String number(double value, int total) {
        return total == 0 ? "NA" : String.format(Locale.ROOT, "%.3f", value / total);
    }
}
