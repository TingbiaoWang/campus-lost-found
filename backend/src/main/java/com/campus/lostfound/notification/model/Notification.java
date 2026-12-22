package com.campus.lostfound.notification.model;

import java.time.LocalDateTime;

public record Notification(
        long id,
        String type,
        String title,
        String content,
        String targetPath,
        LocalDateTime readAt,
        LocalDateTime createdAt) {}
