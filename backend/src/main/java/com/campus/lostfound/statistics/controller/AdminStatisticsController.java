package com.campus.lostfound.statistics.controller;

import com.campus.lostfound.statistics.dto.AdminStatisticsView;
import com.campus.lostfound.statistics.service.StatisticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/statistics")
public class AdminStatisticsController {
    private final StatisticsService statistics;

    public AdminStatisticsController(StatisticsService statistics) {
        this.statistics = statistics;
    }

    @GetMapping
    public AdminStatisticsView getStatistics(@RequestParam(defaultValue = "7") int days) {
        return statistics.getStatistics(days);
    }
}
