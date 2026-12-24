package com.campus.lostfound.matching.repository;

import com.campus.lostfound.matching.dto.MatchingRule;
import com.campus.lostfound.matching.model.MatchScore;
import com.campus.lostfound.matching.model.RecommendationLevel;
import com.campus.lostfound.matching.model.RecommendationReason;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class MatchingRepository {
    private final JdbcTemplate jdbc;

    public MatchingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<Long, MatchingRule> rules() {
        return jdbc
                .query(
                        "SELECT * FROM matching_rule",
                        (rs, row) ->
                                Map.entry(
                                        rs.getLong("category_id"),
                                        new MatchingRule(
                                                rs.getInt("category_weight"),
                                                rs.getInt("location_weight"),
                                                rs.getInt("time_weight"),
                                                rs.getInt("color_weight"),
                                                rs.getInt("text_weight"),
                                                rs.getInt("threshold_score"),
                                                rs.getInt("time_decay_hours"),
                                                rs.getInt("priority_threshold"),
                                                rs.getInt("min_priority_coverage"),
                                                rs.getInt("min_text_score"),
                                                rs.getInt("min_score_gap"),
                                                rs.getInt("version"))))
                .stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    public void saveRule(long categoryId, MatchingRule rule) {
        jdbc.update(
                """
                INSERT INTO matching_rule(category_id,category_weight,location_weight,time_weight,color_weight,text_weight,
                    threshold_score,time_decay_hours,priority_threshold,min_priority_coverage,min_text_score,min_score_gap)
                VALUES(?,?,?,?,?,?,?,?,?,?,?,?)
                ON DUPLICATE KEY UPDATE category_weight=VALUES(category_weight),location_weight=VALUES(location_weight),
                time_weight=VALUES(time_weight),color_weight=VALUES(color_weight),text_weight=VALUES(text_weight),
                threshold_score=VALUES(threshold_score),time_decay_hours=VALUES(time_decay_hours),
                priority_threshold=VALUES(priority_threshold),min_priority_coverage=VALUES(min_priority_coverage),
                min_text_score=VALUES(min_text_score),min_score_gap=VALUES(min_score_gap),version=version+1
                """,
                categoryId,
                rule.categoryWeight(),
                rule.locationWeight(),
                rule.timeWeight(),
                rule.colorWeight(),
                rule.textWeight(),
                rule.thresholdScore(),
                rule.timeDecayHours(),
                rule.priorityThreshold(),
                rule.minPriorityCoverage(),
                rule.minTextScore(),
                rule.minScoreGap());
    }

    public void saveMatch(
            long lostId,
            long foundId,
            MatchScore score,
            RecommendationLevel level,
            RecommendationReason reason,
            int ruleVersion,
            int algorithmVersion) {
        jdbc.update(
                """
                INSERT INTO match_result(lost_report_id,found_report_id,score,category_score,location_score,
                    time_score,color_score,text_score,coverage,time_reliability,time_gap_minutes,recommendation_level,decision_reason,
                    rule_version,algorithm_version,active)
                VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)
                ON DUPLICATE KEY UPDATE score=VALUES(score),category_score=VALUES(category_score),location_score=VALUES(location_score),
                time_score=VALUES(time_score),color_score=VALUES(color_score),text_score=VALUES(text_score),
                coverage=VALUES(coverage),time_reliability=VALUES(time_reliability),time_gap_minutes=VALUES(time_gap_minutes),
                recommendation_level=VALUES(recommendation_level),decision_reason=VALUES(decision_reason),rule_version=VALUES(rule_version),
                algorithm_version=VALUES(algorithm_version),active=1
                """,
                lostId,
                foundId,
                score.total(),
                score.category(),
                score.location(),
                score.time(),
                score.color(),
                score.text(),
                score.coverage(),
                score.timeReliability(),
                score.timeGapMinutes(),
                level.name(),
                reason.name(),
                ruleVersion,
                algorithmVersion);
    }

    public void deactivate(long reportId) {
        jdbc.update(
                "UPDATE match_result SET active=0 WHERE (lost_report_id=? OR found_report_id=?) AND active=1",
                reportId,
                reportId);
    }

    public void deactivatePair(long lostId, long foundId) {
        jdbc.update(
                "UPDATE match_result SET active=0 WHERE lost_report_id=? AND found_report_id=? AND active=1",
                lostId,
                foundId);
    }

    public List<Long> activeFoundIds(long lostId) {
        return jdbc.queryForList(
                "SELECT found_report_id FROM match_result WHERE lost_report_id=? AND active=1",
                Long.class,
                lostId);
    }

    public List<Long> publishedAssociatedLostIds(long foundId) {
        return jdbc.queryForList(
                """
                SELECT m.lost_report_id FROM match_result m JOIN item_report l ON l.id=m.lost_report_id
                WHERE m.found_report_id=? AND l.status='PUBLISHED'
                """,
                Long.class,
                foundId);
    }

    public record MatchRecord(
            long id,
            long lostId,
            long foundId,
            MatchScore score,
            RecommendationLevel level,
            RecommendationReason reason,
            int algorithmVersion,
            int ruleVersion,
            LocalDateTime updatedAt) {}

    private static final String CURRENT =
            """
            FROM match_result m
            JOIN item_report l ON l.id=m.lost_report_id
            JOIN item_report f ON f.id=m.found_report_id
            WHERE m.active=1 AND l.status='PUBLISHED' AND f.status='PUBLISHED'
            AND (l.owner_id=? OR f.owner_id=?)
            """;

    public List<MatchRecord> list(long userId, int page, int size) {
        return jdbc.query(
                "SELECT m.* "
                        + CURRENT
                        + " ORDER BY m.score DESC,m.found_report_id,m.lost_report_id LIMIT ? OFFSET ?",
                (rs, row) ->
                        new MatchRecord(
                                rs.getLong("id"),
                                rs.getLong("lost_report_id"),
                                rs.getLong("found_report_id"),
                                new MatchScore(
                                        rs.getDouble("score"),
                                        rs.getDouble("category_score"),
                                        rs.getDouble("location_score"),
                                        rs.getDouble("time_score"),
                                        rs.getObject("color_score", Double.class),
                                        rs.getDouble("text_score"),
                                        rs.getDouble("coverage"),
                                        rs.getDouble("time_reliability"),
                                        rs.getLong("time_gap_minutes")),
                                RecommendationLevel.valueOf(rs.getString("recommendation_level")),
                                RecommendationReason.valueOf(rs.getString("decision_reason")),
                                rs.getInt("algorithm_version"),
                                rs.getInt("rule_version"),
                                rs.getObject("updated_at", LocalDateTime.class)),
                userId,
                userId,
                size,
                (long) (page - 1) * size);
    }

    public long count(long userId) {
        return jdbc.queryForObject("SELECT COUNT(*) " + CURRENT, Long.class, userId, userId);
    }
}
