package com.campus.lostfound.statistics.repository;

import com.campus.lostfound.statistics.dto.AdminStatisticsView.CategoryCount;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class StatisticsRepository {
    private static final String COMPLETIONS =
            " WHERE done.action='COMPLETE' AND done.next_status='COMPLETED'"
                    + " AND done.created_at>=? AND done.created_at<?";

    public record DayCount(LocalDate day, long count) {}

    private final JdbcTemplate jdbc;

    public StatisticsRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public LocalDate today() {
        return jdbc.queryForObject("SELECT CURRENT_DATE", LocalDate.class);
    }

    public long pendingReviews() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM item_report WHERE status='PENDING'", Long.class);
    }

    public long openDisputes() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM claim_application WHERE status='DISPUTED'", Long.class);
    }

    public List<DayCount> dailyApprovals(LocalDate start, LocalDate end) {
        return jdbc.query(
                """
                SELECT DATE(created_at),COUNT(*)
                FROM report_status_log
                WHERE previous_status='PENDING' AND next_status='PUBLISHED'
                    AND created_at>=? AND created_at<?
                GROUP BY DATE(created_at)
                """,
                (rs, index) -> new DayCount(rs.getDate(1).toLocalDate(), rs.getLong(2)),
                start,
                end);
    }

    public List<DayCount> dailyCompletions(LocalDate start, LocalDate end) {
        return jdbc.query(
                "SELECT DATE(done.created_at),COUNT(*) FROM claim_status_log done"
                        + COMPLETIONS
                        + " GROUP BY DATE(done.created_at)",
                (rs, index) -> new DayCount(rs.getDate(1).toLocalDate(), rs.getLong(2)),
                start,
                end);
    }

    public Double averageHandoverMinutes(LocalDate start, LocalDate end) {
        return jdbc.queryForObject(
                """
                SELECT AVG(TIMESTAMPDIFF(SECOND,
                    (SELECT MAX(accepted.created_at) FROM claim_status_log accepted
                     WHERE accepted.claim_id=done.claim_id AND accepted.action='ACCEPT'
                       AND accepted.id<done.id),
                    done.created_at))/60.0
                FROM claim_status_log done
                """
                        + COMPLETIONS,
                Double.class,
                start,
                end);
    }

    public List<CategoryCount> completedByCategory(LocalDate start, LocalDate end) {
        return jdbc.query(
                """
                SELECT d.id,d.name,COUNT(*) AS completion_count
                FROM claim_status_log done
                JOIN claim_application c ON c.id=done.claim_id
                JOIN item_report r ON r.id=c.found_report_id
                JOIN report_dictionary d ON d.id=r.category_id
                """
                        + COMPLETIONS
                        + " GROUP BY d.id,d.name ORDER BY completion_count DESC,d.id",
                (rs, index) -> new CategoryCount(rs.getLong(1), rs.getString(2), rs.getLong(3)),
                start,
                end);
    }
}
