package com.campus.lostfound.user.dto;

import java.time.LocalDateTime;

public record UserView(
        long id,
        String username,
        String displayName,
        String email,
        String role,
        boolean enabled,
        LocalDateTime createdAt) {}
