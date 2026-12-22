package com.campus.lostfound.user.repository;

import com.campus.lostfound.user.model.UserAccount;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {
    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private UserAccount map(ResultSet rs, int row) throws SQLException {
        return new UserAccount(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("display_name"),
                rs.getString("email"),
                rs.getString("role"),
                rs.getBoolean("enabled"),
                rs.getObject("created_at", LocalDateTime.class));
    }

    public Optional<UserAccount> findByUsername(String username) {
        return jdbc.query("SELECT * FROM sys_user WHERE username = ?", this::map, username).stream()
                .findFirst();
    }

    public Optional<UserAccount> findById(long id) {
        return jdbc.query("SELECT * FROM sys_user WHERE id = ?", this::map, id).stream()
                .findFirst();
    }

    public void create(
            String username, String hash, String name, String email, String role, boolean enabled) {
        jdbc.update(
                "INSERT INTO sys_user(username,password_hash,display_name,email,role,enabled) VALUES(?,?,?,?,?,?)",
                username,
                hash,
                name,
                email,
                role,
                enabled);
    }

    public List<UserAccount> search(String query, int page, int size) {
        String term = "%" + query + "%";
        return jdbc.query(
                "SELECT * FROM sys_user WHERE username LIKE ? OR display_name LIKE ? OR email LIKE ? ORDER BY id DESC LIMIT ? OFFSET ?",
                this::map,
                term,
                term,
                term,
                size,
                (long) (page - 1) * size);
    }

    public long count(String query) {
        String term = "%" + query + "%";
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE username LIKE ? OR display_name LIKE ? OR email LIKE ?",
                Long.class,
                term,
                term,
                term);
    }

    public void update(
            long id, String username, String name, String email, String role, boolean enabled) {
        jdbc.update(
                "UPDATE sys_user SET username=?,display_name=?,email=?,role=?,enabled=? WHERE id=?",
                username,
                name,
                email,
                role,
                enabled,
                id);
    }

    public void updateProfile(long id, String name, String email) {
        jdbc.update("UPDATE sys_user SET display_name=?,email=? WHERE id=?", name, email, id);
    }

    public void updatePassword(long id, String hash) {
        jdbc.update("UPDATE sys_user SET password_hash=? WHERE id=?", hash, id);
    }
}
