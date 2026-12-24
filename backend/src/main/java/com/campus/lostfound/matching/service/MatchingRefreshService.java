package com.campus.lostfound.matching.service;

import com.campus.lostfound.matching.repository.MatchingRepository;
import com.campus.lostfound.report.model.ReportStatus;
import com.campus.lostfound.report.model.ReportType;
import com.campus.lostfound.report.repository.ReportRepository;
import java.util.TreeSet;
import org.springframework.stereotype.Service;

@Service
public class MatchingRefreshService {
    private final ReportRepository reports;
    private final MatchingRepository matches;
    private final MatchingService matching;

    public MatchingRefreshService(
            ReportRepository reports, MatchingRepository matches, MatchingService matching) {
        this.reports = reports;
        this.matches = matches;
        this.matching = matching;
    }

    public void refreshOwned(long ownerId) {
        var lostIds = new TreeSet<Long>();
        for (Long id : reports.publishedReportIds(ownerId)) {
            var report = reports.find(id).orElse(null);
            if (report == null
                    || report.ownerId() != ownerId
                    || report.status() != ReportStatus.PUBLISHED) continue;
            if (report.type() == ReportType.LOST) {
                lostIds.add(id);
            } else {
                lostIds.addAll(reports.lostCandidates(report, MatchScorer.WINDOW_DAYS));
                lostIds.addAll(matches.publishedAssociatedLostIds(id));
            }
        }
        lostIds.forEach(matching::refreshLost);
    }
}
