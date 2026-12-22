package com.campus.lostfound.claim.repository;

import com.campus.lostfound.claim.dto.ClaimMessage;
import com.campus.lostfound.claim.model.ClaimApplication;
import com.campus.lostfound.claim.model.ClaimStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class ClaimRepository {
    private static final String JOIN =
            """
        FROM claim_application c JOIN item_report f ON f.id=c.found_report_id
        LEFT JOIN item_report l ON l.id=c.lost_report_id
        JOIN sys_user claimant ON claimant.id=c.claimant_id JOIN sys_user finder ON finder.id=f.owner_id
        """;
    private static final String SELECT =
            "SELECT c.*,f.owner_id AS finder_id,f.title AS found_title,l.title AS lost_title,"
                    + " claimant.display_name AS claimant_name,finder.display_name AS finder_name "
                    + JOIN;
    private final JdbcTemplate jdbc;

    public ClaimRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private ClaimApplication map(ResultSet rs, int row) throws SQLException {
        return new ClaimApplication(
                rs.getLong("id"),
                rs.getLong("found_report_id"),
                rs.getObject("lost_report_id", Long.class),
                rs.getLong("claimant_id"),
                rs.getLong("finder_id"),
                rs.getString("found_title"),
                rs.getString("lost_title"),
                rs.getString("claimant_name"),
                rs.getString("finder_name"),
                rs.getString("proof"),
                ClaimStatus.valueOf(rs.getString("status")),
                rs.getString("response_reason"),
                rs.getString("handover_location"),
                rs.getObject("handover_at", LocalDateTime.class),
                rs.getBoolean("claimant_confirmed"),
                rs.getBoolean("finder_confirmed"),
                rs.getObject("created_at", LocalDateTime.class),
                rs.getObject("updated_at", LocalDateTime.class));
    }

    public Optional<ClaimApplication> find(long id) {
        return jdbc.query(SELECT + " WHERE c.id=?", this::map, id).stream().findFirst();
    }

    public Optional<ClaimApplication> lock(long id) {
        if (jdbc.queryForList(
                        "SELECT id FROM claim_application WHERE id=? FOR UPDATE", Long.class, id)
                .isEmpty()) {
            return Optional.empty();
        }
        return find(id);
    }

    public long create(long foundId, Long lostId, long claimantId, String proof) {
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        jdbc.update(
                connection -> {
                    var statement =
                            connection.prepareStatement(
                                    "INSERT INTO claim_application(found_report_id,lost_report_id,claimant_id,proof) VALUES(?,?,?,?)",
                                    java.sql.Statement.RETURN_GENERATED_KEYS);
                    statement.setLong(1, foundId);
                    statement.setObject(2, lostId);
                    statement.setLong(3, claimantId);
                    statement.setString(4, proof);
                    return statement;
                },
                key);
        return key.getKey().longValue();
    }

    public boolean hasOpenApplication(long foundId, long claimantId) {
        return jdbc.queryForObject(
                        "SELECT COUNT(*) FROM claim_application WHERE found_report_id=? AND claimant_id=? AND status IN ('PENDING','ACCEPTED','DISPUTED')",
                        Long.class,
                        foundId,
                        claimantId)
                > 0;
    }

    public void accept(long id, String location, LocalDateTime at) {
        jdbc.update(
                "UPDATE claim_application SET status='ACCEPTED',handover_location=?,handover_at=?,response_reason=NULL WHERE id=?",
                location,
                at,
                id);
    }

    public void status(long id, ClaimStatus status, String reason) {
        jdbc.update(
                "UPDATE claim_application SET status=?,response_reason=? WHERE id=?",
                status.name(),
                reason,
                id);
    }

    public void confirm(long id, boolean claimant) {
        String field = claimant ? "claimant_confirmed" : "finder_confirmed";
        jdbc.update("UPDATE claim_application SET " + field + "=1 WHERE id=?", id);
    }

    public void log(
            long claimId,
            long actorId,
            String action,
            ClaimStatus previous,
            ClaimStatus next,
            String reason) {
        jdbc.update(
                "INSERT INTO claim_status_log(claim_id,actor_id,action,previous_status,next_status,reason) VALUES(?,?,?,?,?,?)",
                claimId,
                actorId,
                action,
                previous == null ? null : previous.name(),
                next.name(),
                reason);
    }

    public List<ClaimApplication> pendingForReport(long reportId) {
        return jdbc.query(
                SELECT
                        + " WHERE c.status='PENDING' AND (c.found_report_id=? OR c.lost_report_id=?) ORDER BY c.id",
                this::map,
                reportId,
                reportId);
    }

    public List<ClaimApplication> list(Long actorId, ClaimStatus status, int page, int size) {
        return jdbc.query(
                SELECT
                        + " WHERE (? IS NULL OR c.claimant_id=? OR f.owner_id=?) AND (? IS NULL OR c.status=?) ORDER BY c.updated_at DESC,c.id DESC LIMIT ? OFFSET ?",
                this::map,
                actorId,
                actorId,
                actorId,
                status == null ? null : status.name(),
                status == null ? null : status.name(),
                size,
                (long) (page - 1) * size);
    }

    public long count(Long actorId, ClaimStatus status) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) "
                        + JOIN
                        + " WHERE (? IS NULL OR c.claimant_id=? OR f.owner_id=?) AND (? IS NULL OR c.status=?)",
                Long.class,
                actorId,
                actorId,
                actorId,
                status == null ? null : status.name(),
                status == null ? null : status.name());
    }

    public List<ClaimMessage> messages(long claimId) {
        return jdbc.query(
                "SELECT m.id,m.sender_id,u.display_name,m.content,m.created_at FROM claim_message m JOIN sys_user u ON u.id=m.sender_id WHERE m.claim_id=? ORDER BY m.id",
                (rs, row) ->
                        new ClaimMessage(
                                rs.getLong("id"),
                                rs.getLong("sender_id"),
                                rs.getString("display_name"),
                                rs.getString("content"),
                                rs.getObject("created_at", LocalDateTime.class)),
                claimId);
    }

    public void addMessage(long claimId, long senderId, String content) {
        jdbc.update(
                "INSERT INTO claim_message(claim_id,sender_id,content) VALUES(?,?,?)",
                claimId,
                senderId,
                content);
    }
}
