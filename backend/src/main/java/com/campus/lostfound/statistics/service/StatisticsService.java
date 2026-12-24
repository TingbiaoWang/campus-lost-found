package com.campus.lostfound.statistics.service;

import com.campus.lostfound.statistics.dto.AdminStatisticsView;
import com.campus.lostfound.statistics.dto.AdminStatisticsView.DailyActivity;
import com.campus.lostfound.statistics.repository.StatisticsRepository;
import com.campus.lostfound.statistics.repository.StatisticsRepository.DayCount;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StatisticsService {
    private final StatisticsRepository statistics;

    public StatisticsService(StatisticsRepository statistics) {
        this.statistics = statistics;
    }

    @Transactional(readOnly = true)
    public AdminStatisticsView getStatistics(int days) {
        if (days != 7 && days != 30 && days != 90)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "统计周期请选择7天、30天或90天");
        LocalDate today = statistics.today();
        LocalDate end = today.plusDays(1);
        LocalDate start = end.minusDays(days);
        var approvals = byDay(statistics.dailyApprovals(start, end));
        var completions = byDay(statistics.dailyCompletions(start, end));
        var activity =
                start.datesUntil(end)
                        .map(
                                date ->
                                        new DailyActivity(
                                                date,
                                                approvals.getOrDefault(date, 0L),
                                                completions.getOrDefault(date, 0L)))
                        .toList();
        return new AdminStatisticsView(
                start,
                today,
                statistics.pendingReviews(),
                statistics.openDisputes(),
                activity.stream().mapToLong(DailyActivity::approvals).sum(),
                activity.stream().mapToLong(DailyActivity::completions).sum(),
                statistics.averageHandoverMinutes(start, end),
                activity,
                statistics.completedByCategory(start, end));
    }

    private Map<LocalDate, Long> byDay(List<DayCount> counts) {
        return counts.stream().collect(Collectors.toMap(DayCount::day, DayCount::count));
    }
}
