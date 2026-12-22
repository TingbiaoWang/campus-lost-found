package com.campus.lostfound.report.model;

import com.campus.lostfound.report.dto.ReportView;
import java.time.LocalDateTime;
import java.util.List;

public record ItemReport(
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
        String color,
        String brand,
        String description,
        String privateFeature,
        ReportStatus status,
        String reviewReason,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
    public ReportView view(boolean canViewPrivate, List<Long> photos) {
        return new ReportView(
                id,
                ownerId,
                ownerName,
                type,
                title,
                categoryId,
                categoryName,
                locationId,
                locationName,
                occurredAt,
                color,
                brand,
                description,
                canViewPrivate ? privateFeature : null,
                status,
                canViewPrivate ? reviewReason : null,
                createdAt,
                updatedAt,
                photos);
    }
}
