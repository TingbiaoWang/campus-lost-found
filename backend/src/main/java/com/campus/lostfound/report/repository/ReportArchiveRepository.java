package com.campus.lostfound.report.repository;

import com.campus.lostfound.report.dto.ReportArchiveView;
import com.campus.lostfound.report.model.ReportStatus;
import com.campus.lostfound.report.model.ReportType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ReportArchiveRepository {
    private static final String ENDED = "r.status IN ('COMPLETED','REJECTED','WITHDRAWN')";
    private static final String ARCHIVED = "r.status='ARCHIVED'";
    private static final String FILTER = " AND (r.title LIKE ? OR r.description LIKE ?)";
    private final JdbcTemplate jdbc;

    public ReportArchiveRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<ReportArchiveView> list(boolean archived, String query, int page, int size) {
        String term = "%" + query.strip() + "%";
        return jdbc.query(
                """
                SELECT r.id,r.title,r.type,r.status,r.updated_at,c.name AS category_name,
                       l.name AS location_name,a.previous_status,a.reason
                FROM item_report r
                JOIN report_dictionary c ON c.id=r.category_id
                JOIN report_dictionary l ON l.id=r.location_id
                LEFT JOIN report_status_log a ON r.status='ARCHIVED' AND a.id=(
                    SELECT MAX(h.id) FROM report_status_log h
                    WHERE h.report_id=r.id AND h.next_status='ARCHIVED')
                WHERE
                """
                        + (archived ? ARCHIVED : ENDED)
                        + FILTER
                        + " ORDER BY r.updated_at DESC,r.id DESC LIMIT ? OFFSET ?",
                this::map,
                term,
                term,
                size,
                (long) (page - 1) * size);
    }

    public long count(boolean archived, String query) {
        String term = "%" + query.strip() + "%";
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM item_report r WHERE "
                        + (archived ? ARCHIVED : ENDED)
                        + FILTER,
                Long.class,
                term,
                term);
    }

    public Optional<ReportStatus> previousStatus(long id) {
        return jdbc
                .query(
                        """
                        SELECT previous_status FROM report_status_log
                        WHERE report_id=? AND next_status='ARCHIVED' ORDER BY id DESC LIMIT 1
                        """,
                        (rs, index) -> status(rs.getString(1)),
                        id)
                .stream()
                .filter(Objects::nonNull)
                .findFirst();
    }

    private ReportArchiveView map(ResultSet rs, int index) throws SQLException {
        return new ReportArchiveView(
                rs.getLong("id"),
                rs.getString("title"),
                ReportType.valueOf(rs.getString("type")),
                rs.getString("category_name"),
                rs.getString("location_name"),
                status(rs.getString("status")),
                status(rs.getString("previous_status")),
                rs.getString("reason"),
                rs.getObject("updated_at", LocalDateTime.class));
    }

    private ReportStatus status(String value) {
        return value == null ? null : ReportStatus.valueOf(value);
    }
}
