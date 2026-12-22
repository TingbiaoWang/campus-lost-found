package com.campus.lostfound.report.dto;

import java.util.List;

public record ReportSummary(
        long lostCount, long foundCount, long completedCount, List<ReportView> recentReports) {}
