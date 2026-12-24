package com.campus.lostfound.statistics.dto;

import java.time.LocalDate;
import java.util.List;

public record AdminStatisticsView(
        LocalDate startDate,
        LocalDate endDate,
        long pendingReviews,
        long openDisputes,
        long approvedReports,
        long completedClaims,
        Double averageHandoverMinutes,
        List<DailyActivity> activity,
        List<CategoryCount> completedByCategory) {

    public record DailyActivity(LocalDate date, long approvals, long completions) {}

    public record CategoryCount(long categoryId, String categoryName, long completions) {}
}
