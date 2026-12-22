package com.campus.lostfound.user.repository;

import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RegistrationEmailCodeRepository {
    private final JdbcTemplate jdbc;

    public RegistrationEmailCodeRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Code(
            String hash, LocalDateTime sentAt, LocalDateTime expiresAt, int failedAttempts) {}

    public void ensureEmail(String email) {
        jdbc.update(
                "INSERT INTO registration_email_code(email) VALUES(?) ON DUPLICATE KEY UPDATE email=email",
                email);
    }

    public Optional<Code> lock(String email) {
        return jdbc
                .query(
                        "SELECT code_hash,sent_at,expires_at,failed_attempts FROM registration_email_code WHERE email=? FOR UPDATE",
                        (rs, row) ->
                                new Code(
                                        rs.getString("code_hash"),
                                        rs.getObject("sent_at", LocalDateTime.class),
                                        rs.getObject("expires_at", LocalDateTime.class),
                                        rs.getInt("failed_attempts")),
                        email)
                .stream()
                .findFirst();
    }

    public void save(String email, String hash, LocalDateTime sentAt, LocalDateTime expiresAt) {
        jdbc.update(
                "UPDATE registration_email_code SET code_hash=?,sent_at=?,expires_at=?,failed_attempts=0 WHERE email=?",
                hash,
                sentAt,
                expiresAt,
                email);
    }

    public void recordFailure(String email) {
        jdbc.update(
                "UPDATE registration_email_code SET failed_attempts=failed_attempts+1 WHERE email=?",
                email);
    }

    public void consume(String email) {
        jdbc.update(
                "UPDATE registration_email_code SET code_hash=NULL,expires_at=NULL WHERE email=?",
                email);
    }
}
