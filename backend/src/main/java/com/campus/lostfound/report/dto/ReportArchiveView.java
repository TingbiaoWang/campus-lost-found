package com.campus.lostfound.report.dto;

import com.campus.lostfound.report.model.ReportStatus;
import com.campus.lostfound.report.model.ReportType;
import java.time.LocalDateTime;

public record ReportArchiveView(
        long id,
        String title,
        ReportType type,
        String categoryName,
        String locationName,
        ReportStatus status,
        ReportStatus previousStatus,
        String archiveReason,
        LocalDateTime updatedAt) {}
