package com.campus.lostfound.report.repository;

import com.campus.lostfound.report.dto.ReportLogView;
import com.campus.lostfound.report.dto.ReportRequest;
import com.campus.lostfound.report.model.ItemReport;
import com.campus.lostfound.report.model.ReportStatus;
import com.campus.lostfound.report.model.ReportType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class ReportRepository {
    private static final String JOIN =
            " FROM item_report r JOIN sys_user u ON u.id=r.owner_id JOIN report_dictionary c ON c.id=r.category_id JOIN report_dictionary l ON l.id=r.location_id";
    private static final String SELECT =
            "SELECT r.*,u.display_name AS owner_name,c.name AS category_name,l.name AS location_name"
                    + JOIN;
    private final JdbcTemplate jdbc;

    public ReportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private ItemReport map(ResultSet rs, int row) throws SQLException {
        return new ItemReport(
                rs.getLong("id"),
                rs.getLong("owner_id"),
                rs.getString("owner_name"),
                ReportType.valueOf(rs.getString("type")),
                rs.getString("title"),
                rs.getLong("category_id"),
                rs.getString("category_name"),
                rs.getLong("location_id"),
                rs.getString("location_name"),
                rs.getObject("occurred_at", LocalDateTime.class),
                rs.getObject("occurred_at_start", LocalDateTime.class),
                rs.getString("color"),
                rs.getString("brand"),
                rs.getString("description"),
                rs.getString("private_feature"),
                ReportStatus.valueOf(rs.getString("status")),
                rs.getString("review_reason"),
                rs.getObject("created_at", LocalDateTime.class),
                rs.getObject("updated_at", LocalDateTime.class));
    }

    public Optional<ItemReport> find(long id) {
        return jdbc.query(SELECT + " WHERE r.id=?", this::map, id).stream().findFirst();
    }

    public Optional<ItemReport> lock(long id) {
        if (jdbc.queryForList("SELECT id FROM item_report WHERE id=? FOR UPDATE", Long.class, id)
                .isEmpty()) {
            return Optional.empty();
        }
        return find(id);
    }

    public List<Long> publishedLostReportIds() {
        return jdbc.queryForList(
                "SELECT id FROM item_report WHERE type='LOST' AND status='PUBLISHED' ORDER BY id",
                Long.class);
    }

    public List<Long> publishedReportIds(long ownerId) {
        return jdbc.queryForList(
                "SELECT id FROM item_report WHERE status='PUBLISHED' AND owner_id=? ORDER BY id",
                Long.class,
                ownerId);
    }

    public List<ItemReport> foundCandidates(ItemReport lost, int windowDays) {
        return jdbc.query(
                SELECT
                        + """
                         WHERE r.status='PUBLISHED' AND r.type='FOUND' AND r.category_id=?
                         AND r.owner_id<>? AND r.occurred_at BETWEEN ? AND ?
                        """,
                this::map,
                lost.categoryId(),
                lost.ownerId(),
                lost.earliestOccurrence(),
                lost.occurredAt().plusDays(windowDays));
    }

    public List<Long> lostCandidates(ItemReport found, int windowDays) {
        return jdbc.queryForList(
                """
                SELECT id FROM item_report
                WHERE status='PUBLISHED' AND type='LOST' AND category_id=? AND owner_id<>?
                AND occurred_at>=? AND COALESCE(occurred_at_start,occurred_at)<=?
                """,
                Long.class,
                found.categoryId(),
                found.ownerId(),
                found.occurredAt().minusDays(windowDays),
                found.occurredAt());
    }

    public record Results(List<ItemReport> items, long total) {}

    public Results search(
            Long ownerId,
            ReportStatus status,
            ReportType type,
            Long categoryId,
            List<Long> locationIds,
            String query,
            LocalDateTime start,
            LocalDateTime end,
            int page,
            int size) {
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (ownerId != null) {
            where.append(" AND r.owner_id=?");
            args.add(ownerId);
        }
        if (status != null) {
            where.append(" AND r.status=?");
            args.add(status.name());
        }
        if (type != null) {
            where.append(" AND r.type=?");
            args.add(type.name());
        }
        if (categoryId != null) {
            where.append(" AND r.category_id=?");
            args.add(categoryId);
        }
        if (locationIds != null && !locationIds.isEmpty()) {
            where.append(" AND r.location_id IN (")
                    .append(
                            String.join(
                                    ",", java.util.Collections.nCopies(locationIds.size(), "?")))
                    .append(")");
            args.addAll(locationIds);
        }
        if (query != null && !query.isBlank()) {
            where.append(
                    " AND (r.title LIKE ? OR r.description LIKE ? OR r.brand LIKE ? OR r.color LIKE ?)");
            String term = "%" + query.strip() + "%";
            for (int i = 0; i < 4; i++) args.add(term);
        }
        if (start != null) {
            where.append(" AND r.occurred_at>=?");
            args.add(start);
        }
        if (end != null) {
            where.append(" AND COALESCE(r.occurred_at_start,r.occurred_at)<=?");
            args.add(end);
        }
        long total =
                jdbc.queryForObject("SELECT COUNT(*)" + JOIN + where, Long.class, args.toArray());
        args.add(size);
        args.add((long) (page - 1) * size);
        List<ItemReport> items =
                jdbc.query(
                        SELECT + where + " ORDER BY r.updated_at DESC,r.id DESC LIMIT ? OFFSET ?",
                        this::map,
                        args.toArray());
        return new Results(items, total);
    }

    public long create(long ownerId, ReportRequest body) {
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        jdbc.update(
                connection -> {
                    var ps =
                            connection.prepareStatement(
                                    """
                                    INSERT INTO item_report(owner_id,type,title,category_id,location_id,occurred_at,
                                        occurred_at_start,color,brand,description,private_feature,status)
                                    VALUES(?,?,?,?,?,?,?,?,?,?,?,'PENDING')
                                    """,
                                    java.sql.Statement.RETURN_GENERATED_KEYS);
                    ps.setLong(1, ownerId);
                    ps.setString(2, body.type().name());
                    ps.setString(3, body.title().strip());
                    ps.setLong(4, body.categoryId());
                    ps.setLong(5, body.locationId());
                    ps.setObject(6, body.occurredAt());
                    ps.setObject(7, body.occurredAtStart());
                    ps.setString(8, body.color());
                    ps.setString(9, body.brand());
                    ps.setString(10, body.description().strip());
                    ps.setString(11, body.privateFeature());
                    return ps;
                },
                key);
        return key.getKey().longValue();
    }

    public void update(long id, ReportRequest body) {
        jdbc.update(
                """
                UPDATE item_report SET type=?,title=?,category_id=?,location_id=?,occurred_at=?,
                    occurred_at_start=?,color=?,brand=?,description=?,private_feature=?,
                    status='PENDING',review_reason=NULL WHERE id=?
                """,
                body.type().name(),
                body.title().strip(),
                body.categoryId(),
                body.locationId(),
                body.occurredAt(),
                body.occurredAtStart(),
                body.color(),
                body.brand(),
                body.description().strip(),
                body.privateFeature(),
                id);
    }

    public void status(long id, ReportStatus status, String reason) {
        jdbc.update(
                "UPDATE item_report SET status=?,review_reason=? WHERE id=?",
                status.name(),
                reason,
                id);
    }

    public List<Long> photoIds(long reportId) {
        return jdbc.queryForList(
                "SELECT id FROM item_report_photo WHERE report_id=? ORDER BY id",
                Long.class,
                reportId);
    }

    public record Photo(long reportId, String contentType, byte[] data) {}

    public Optional<Photo> photo(long id) {
        return jdbc
                .query(
                        "SELECT report_id,content_type,image_data FROM item_report_photo WHERE id=?",
                        (rs, row) ->
                                new Photo(
                                        rs.getLong("report_id"),
                                        rs.getString("content_type"),
                                        rs.getBytes("image_data")),
                        id)
                .stream()
                .findFirst();
    }

    public void addPhoto(long reportId, String contentType, byte[] data) {
        jdbc.update(
                "INSERT INTO item_report_photo(report_id,content_type,image_data) VALUES(?,?,?)",
                reportId,
                contentType,
                data);
    }

    public void removePhoto(long reportId, long photoId) {
        jdbc.update("DELETE FROM item_report_photo WHERE report_id=? AND id=?", reportId, photoId);
    }

    public void log(
            long reportId, long actorId, ReportStatus previous, ReportStatus next, String reason) {
        jdbc.update(
                "INSERT INTO report_status_log(report_id,actor_id,previous_status,next_status,reason) VALUES(?,?,?,?,?)",
                reportId,
                actorId,
                previous == null ? null : previous.name(),
                next.name(),
                reason);
    }

    public long count(ReportType type, ReportStatus status) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM item_report WHERE status=? AND (? IS NULL OR type=?)",
                Long.class,
                status.name(),
                type == null ? null : type.name(),
                type == null ? null : type.name());
    }

    public long countCompletedFound() {
        return jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM item_report r
                WHERE r.type='FOUND' AND (r.status='COMPLETED' OR (r.status='ARCHIVED' AND EXISTS (
                    SELECT 1 FROM report_status_log l WHERE l.report_id=r.id AND l.next_status='COMPLETED'
                )))
                """,
                Long.class);
    }

    public List<ReportLogView> logs(String query, int page, int size) {
        String term = "%" + query.strip() + "%";
        return jdbc.query(
                "SELECT l.*,r.title,u.display_name FROM report_status_log l JOIN item_report r ON r.id=l.report_id JOIN sys_user u ON u.id=l.actor_id WHERE r.title LIKE ? OR u.display_name LIKE ? ORDER BY l.id DESC LIMIT ? OFFSET ?",
                (rs, row) ->
                        new ReportLogView(
                                rs.getLong("id"),
                                rs.getLong("report_id"),
                                rs.getString("title"),
                                rs.getString("display_name"),
                                rs.getString("previous_status"),
                                rs.getString("next_status"),
                                rs.getString("reason"),
                                rs.getObject("created_at", LocalDateTime.class)),
                term,
                term,
                size,
                (long) (page - 1) * size);
    }

    public long countLogs(String query) {
        String term = "%" + query.strip() + "%";
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM report_status_log l JOIN item_report r ON r.id=l.report_id JOIN sys_user u ON u.id=l.actor_id WHERE r.title LIKE ? OR u.display_name LIKE ?",
                Long.class,
                term,
                term);
    }
}
