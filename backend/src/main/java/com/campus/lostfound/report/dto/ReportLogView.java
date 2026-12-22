package com.campus.lostfound.report.dto;

import java.time.LocalDateTime;

public record ReportLogView(
        long id,
        long reportId,
        String title,
        String actorName,
        String previousStatus,
        String nextStatus,
        String reason,
        LocalDateTime createdAt) {}
