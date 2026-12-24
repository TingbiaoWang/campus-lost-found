package com.campus.lostfound.matching.service;

import com.campus.lostfound.report.repository.ReportRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MatchingRefreshJob {
    private static final Logger log = LoggerFactory.getLogger(MatchingRefreshJob.class);
    private final ReportRepository reports;
    private final MatchingService matching;

    public MatchingRefreshJob(ReportRepository reports, MatchingService matching) {
        this.reports = reports;
        this.matching = matching;
    }

    @Scheduled(
            fixedDelayString = "${app.matching.refresh-delay-ms:120000}",
            initialDelayString = "${app.matching.initial-delay-ms:15000}")
    public void refreshPublished() {
        for (Long id : reports.publishedLostReportIds()) {
            try {
                matching.refreshLost(id);
            } catch (RuntimeException e) {
                log.warn("Matching refresh failed for report {}", id, e);
            }
        }
    }
}
