package com.campus.lostfound.matching.repository;

import com.campus.lostfound.matching.dto.MatchingRule;
import com.campus.lostfound.matching.model.MatchScore;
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
                                                rs.getInt("version"))))
                .stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    public void saveRule(long categoryId, MatchingRule rule) {
        jdbc.update(
                """
                INSERT INTO matching_rule(category_id,category_weight,location_weight,time_weight,color_weight,text_weight,threshold_score)
                VALUES(?,?,?,?,?,?,?)
                ON DUPLICATE KEY UPDATE category_weight=VALUES(category_weight),location_weight=VALUES(location_weight),
                time_weight=VALUES(time_weight),color_weight=VALUES(color_weight),text_weight=VALUES(text_weight),
                threshold_score=VALUES(threshold_score),version=version+1
                """,
                categoryId,
                rule.categoryWeight(),
                rule.locationWeight(),
                rule.timeWeight(),
                rule.colorWeight(),
                rule.textWeight(),
                rule.thresholdScore());
    }

    public void saveMatch(long lostId, long foundId, MatchScore score, int ruleVersion) {
        jdbc.update(
                """
                INSERT INTO match_result(lost_report_id,found_report_id,score,category_score,location_score,time_score,color_score,text_score,coverage,rule_version,active)
                VALUES(?,?,?,?,?,?,?,?,?,?,1)
                ON DUPLICATE KEY UPDATE score=VALUES(score),category_score=VALUES(category_score),location_score=VALUES(location_score),
                time_score=VALUES(time_score),color_score=VALUES(color_score),text_score=VALUES(text_score),
                coverage=VALUES(coverage),rule_version=VALUES(rule_version),active=1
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
                ruleVersion);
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

    public record MatchRecord(
            long id,
            long lostId,
            long foundId,
            MatchScore score,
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
                "SELECT m.* " + CURRENT + " ORDER BY m.score DESC,m.id DESC LIMIT ? OFFSET ?",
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
                                        rs.getDouble("coverage")),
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
