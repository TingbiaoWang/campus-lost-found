package com.campus.lostfound.user.model;

import com.campus.lostfound.user.dto.UserView;
import java.time.LocalDateTime;

public record UserAccount(
        long id,
        String username,
        String passwordHash,
        String displayName,
        String email,
        String role,
        boolean enabled,
        LocalDateTime createdAt) {
    public UserView view() {
        return new UserView(id, username, displayName, email, role, enabled, createdAt);
    }
}
