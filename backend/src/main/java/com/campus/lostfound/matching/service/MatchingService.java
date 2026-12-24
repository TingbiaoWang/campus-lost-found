package com.campus.lostfound.matching.service;

import com.campus.lostfound.matching.dto.*;
import com.campus.lostfound.matching.model.RecommendationLevel;
import com.campus.lostfound.matching.repository.MatchingRepository;
import com.campus.lostfound.notification.service.NotificationService;
import com.campus.lostfound.report.dto.DictionaryEntry;
import com.campus.lostfound.report.model.*;
import com.campus.lostfound.report.repository.ReportRepository;
import com.campus.lostfound.report.service.DictionaryService;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MatchingService {
    private static final int ALGORITHM_VERSION = 2;
    private final MatchingRepository matches;
    private final ReportRepository reports;
    private final DictionaryService dictionaries;
    private final MatchScorer scorer;
    private final NotificationService notifications;

    public MatchingService(
            MatchingRepository matches,
            ReportRepository reports,
            DictionaryService dictionaries,
            MatchScorer scorer,
            NotificationService notifications) {
        this.matches = matches;
        this.reports = reports;
        this.dictionaries = dictionaries;
        this.scorer = scorer;
        this.notifications = notifications;
    }

    public List<CategoryRuleView> rules() {
        var configured = matches.rules();
        return dictionaries.list(DictionaryType.CATEGORY, true).stream()
                .map(
                        category ->
                                new CategoryRuleView(
                                        category.id(),
                                        category.name(),
                                        configured.getOrDefault(
                                                category.id(),
                                                MatchingRule.defaults(category.name()))))
                .toList();
    }

    @Transactional
    public void saveRule(long categoryId, MatchingRule rule) {
        dictionaries.requireActive(categoryId, DictionaryType.CATEGORY);
        if (rule.totalWeight() != 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "各项权重之和必须为100");
        if (rule.priorityThreshold() < rule.thresholdScore())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "重点提醒阈值不能低于展示阈值");
        matches.saveRule(categoryId, rule);
    }

    public void invalidateReport(long reportId) {
        matches.deactivate(reportId);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void refreshLost(long id) {
        // Every refresh direction locks the same lost report before ranking its full candidate set.
        ItemReport lost = reports.lock(id).orElse(null);
        if (lost == null
                || lost.type() != ReportType.LOST
                || lost.status() != ReportStatus.PUBLISHED) return;
        MatchingRule rule =
                matches.rules()
                        .getOrDefault(
                                lost.categoryId(), MatchingRule.defaults(lost.categoryName()));
        Map<Long, DictionaryEntry> locations =
                dictionaries.list(DictionaryType.LOCATION, true).stream()
                        .collect(Collectors.toMap(DictionaryEntry::id, Function.identity()));
        var foundReports = reports.foundCandidates(lost, MatchScorer.WINDOW_DAYS);
        var foundById =
                foundReports.stream()
                        .collect(Collectors.toMap(ItemReport::id, Function.identity()));
        var recommendations =
                MatchRanking.rank(
                        foundReports.stream()
                                .map(
                                        found ->
                                                new MatchRanking.Candidate(
                                                        found.id(),
                                                        scorer.score(lost, found, rule, locations)))
                                .toList(),
                        rule);
        var stale = new HashSet<>(matches.activeFoundIds(lost.id()));
        for (var recommendation : recommendations) {
            var candidate = recommendation.candidate();
            ItemReport found = foundById.get(candidate.foundId());
            stale.remove(found.id());
            matches.saveMatch(
                    lost.id(),
                    found.id(),
                    candidate.score(),
                    recommendation.level(),
                    recommendation.reason(),
                    rule.version(),
                    ALGORITHM_VERSION);
            if (recommendation.level() == RecommendationLevel.PRIORITY) notifyMatch(lost, found);
        }
        for (Long foundId : stale) matches.deactivatePair(lost.id(), foundId);
    }

    private void notifyMatch(ItemReport lost, ItemReport found) {
        String key = "MATCH:" + lost.id() + ":" + found.id();
        notifications.sendOnce(
                lost.ownerId(),
                "MATCH",
                "发现重点候选",
                "您的寻物信息“" + lost.title() + "”发现证据较充分的拾物线索，请核实。",
                "/matches",
                key);
        notifications.sendOnce(
                found.ownerId(),
                "MATCH",
                "发现重点候选",
                "您的拾物信息“" + found.title() + "”发现证据较充分的寻物线索，请核实。",
                "/matches",
                key);
    }

    public record Page(List<MatchView> items, long total, int page, int size) {}

    @Transactional(readOnly = true)
    public Page list(long userId, int page, int size) {
        if (page < 1 || size < 1 || size > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "分页参数无效");
        var items =
                matches.list(userId, page, size).stream()
                        .map(
                                record -> {
                                    ItemReport lost = reports.find(record.lostId()).orElseThrow();
                                    ItemReport found = reports.find(record.foundId()).orElseThrow();
                                    return new MatchView(
                                            record.id(),
                                            lost.view(false, reports.photoIds(lost.id())),
                                            found.view(false, reports.photoIds(found.id())),
                                            record.score(),
                                            record.level(),
                                            record.reason(),
                                            record.algorithmVersion(),
                                            record.ruleVersion(),
                                            record.updatedAt());
                                })
                        .toList();
        return new Page(items, matches.count(userId), page, size);
    }
}
