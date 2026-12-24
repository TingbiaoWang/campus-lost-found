package com.campus.lostfound.report.dto;

import com.campus.lostfound.report.model.ReportStatus;
import com.campus.lostfound.report.model.ReportType;
import java.time.LocalDateTime;
import java.util.List;

public record ReportView(
        long id,
        long ownerId,
        String ownerName,
        ReportType type,
        String title,
        long categoryId,
        String categoryName,
        long locationId,
        String locationName,
        LocalDateTime occurredAt,
        LocalDateTime occurredAtStart,
        String color,
        String brand,
        String description,
        String privateFeature,
        ReportStatus status,
        String reviewReason,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<Long> photoIds) {}
