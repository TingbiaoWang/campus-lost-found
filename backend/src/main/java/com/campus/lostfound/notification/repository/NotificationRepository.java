package com.campus.lostfound.notification.repository;

import com.campus.lostfound.notification.model.Notification;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class NotificationRepository {
    private final JdbcTemplate jdbc;

    public NotificationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void create(
            long userId,
            String type,
            String title,
            String content,
            String targetPath,
            String eventKey) {
        jdbc.update(
                """
                INSERT INTO notification(user_id,type,title,content,target_path,event_key)
                VALUES(?,?,?,?,?,?) ON DUPLICATE KEY UPDATE id=id
                """,
                userId,
                type,
                title,
                content,
                targetPath,
                eventKey);
    }

    public List<Notification> list(long userId, boolean unreadOnly, int page, int size) {
        return jdbc.query(
                """
                SELECT id,type,title,content,target_path,read_at,created_at FROM notification
                WHERE user_id=? AND (?=FALSE OR read_at IS NULL)
                ORDER BY id DESC LIMIT ? OFFSET ?
                """,
                (rs, row) ->
                        new Notification(
                                rs.getLong("id"),
                                rs.getString("type"),
                                rs.getString("title"),
                                rs.getString("content"),
                                rs.getString("target_path"),
                                rs.getObject("read_at", LocalDateTime.class),
                                rs.getObject("created_at", LocalDateTime.class)),
                userId,
                unreadOnly,
                size,
                (long) (page - 1) * size);
    }

    public long count(long userId, boolean unreadOnly) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM notification WHERE user_id=? AND (?=FALSE OR read_at IS NULL)",
                Long.class,
                userId,
                unreadOnly);
    }

    public void markRead(long userId, Long id) {
        jdbc.update(
                "UPDATE notification SET read_at=CURRENT_TIMESTAMP WHERE user_id=? AND read_at IS NULL AND (? IS NULL OR id=?)",
                userId,
                id,
                id);
    }
}
