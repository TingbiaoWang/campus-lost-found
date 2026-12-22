package com.campus.lostfound.report.repository;

import com.campus.lostfound.report.dto.DictionaryEntry;
import com.campus.lostfound.report.model.DictionaryType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DictionaryRepository {
    private final JdbcTemplate jdbc;

    public DictionaryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private DictionaryEntry map(ResultSet rs, int row) throws SQLException {
        return new DictionaryEntry(
                rs.getLong("id"),
                DictionaryType.valueOf(rs.getString("type")),
                rs.getString("name"),
                rs.getObject("parent_id", Long.class),
                rs.getBoolean("enabled"));
    }

    public List<DictionaryEntry> list(DictionaryType type) {
        return jdbc.query(
                "SELECT * FROM report_dictionary WHERE type=? ORDER BY parent_id,id",
                this::map,
                type.name());
    }

    public void lockType(DictionaryType type) {
        jdbc.queryForList(
                "SELECT id FROM report_dictionary WHERE type=? ORDER BY id FOR UPDATE",
                Long.class,
                type.name());
    }

    public Optional<DictionaryEntry> find(long id) {
        return jdbc.query("SELECT * FROM report_dictionary WHERE id=?", this::map, id).stream()
                .findFirst();
    }

    public boolean nameExists(DictionaryType type, String name, Long parentId, Long excludeId) {
        return jdbc.queryForObject(
                        "SELECT COUNT(*) FROM report_dictionary WHERE type=? AND name=? AND parent_id <=> ? AND (? IS NULL OR id<>?)",
                        Long.class,
                        type.name(),
                        name,
                        parentId,
                        excludeId,
                        excludeId)
                > 0;
    }

    public void create(DictionaryType type, String name, Long parentId, boolean enabled) {
        jdbc.update(
                "INSERT INTO report_dictionary(type,name,parent_id,enabled) VALUES(?,?,?,?)",
                type.name(),
                name,
                parentId,
                enabled);
    }

    public void update(long id, String name, Long parentId, boolean enabled) {
        jdbc.update(
                "UPDATE report_dictionary SET name=?,parent_id=?,enabled=? WHERE id=?",
                name,
                parentId,
                enabled,
                id);
    }
}
