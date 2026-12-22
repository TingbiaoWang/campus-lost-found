package com.campus.lostfound.matching.service;

import com.campus.lostfound.matching.dto.*;
import com.campus.lostfound.matching.repository.MatchingRepository;
import com.campus.lostfound.notification.service.NotificationService;
import com.campus.lostfound.report.dto.DictionaryEntry;
import com.campus.lostfound.report.model.*;
import com.campus.lostfound.report.repository.ReportRepository;
import com.campus.lostfound.report.service.DictionaryService;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MatchingService {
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
        matches.saveRule(categoryId, rule);
    }

    public void invalidateReport(long reportId) {
        matches.deactivate(reportId);
    }

    @Transactional
    public void refresh(long id) {
        // Keep the source report unchanged while its candidates are scored.
        ItemReport source = reports.lock(id).orElse(null);
        if (source == null || source.status() != ReportStatus.PUBLISHED) return;
        MatchingRule rule =
                matches.rules()
                        .getOrDefault(
                                source.categoryId(), MatchingRule.defaults(source.categoryName()));
        Map<Long, DictionaryEntry> locations =
                dictionaries.list(DictionaryType.LOCATION, true).stream()
                        .collect(Collectors.toMap(DictionaryEntry::id, Function.identity()));
        for (ItemReport candidate : reports.matchCandidates(source)) {
            ItemReport lost = source.type() == ReportType.LOST ? source : candidate;
            ItemReport found = source.type() == ReportType.FOUND ? source : candidate;
            var score = scorer.score(lost, found, rule, locations);
            if (score.coverage() < 50 || score.total() < rule.thresholdScore()) {
                matches.deactivatePair(lost.id(), found.id());
                continue;
            }
            matches.saveMatch(lost.id(), found.id(), score, rule.version());
            String key = "MATCH:" + lost.id() + ":" + found.id();
            notifications.sendOnce(
                    lost.ownerId(),
                    "MATCH",
                    "发现潜在匹配",
                    "您的寻物信息“" + lost.title() + "”发现可能相关的拾物信息。",
                    "/matches",
                    key);
            notifications.sendOnce(
                    found.ownerId(),
                    "MATCH",
                    "发现潜在匹配",
                    "您的拾物信息“" + found.title() + "”发现可能相关的寻物信息。",
                    "/matches",
                    key);
        }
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
                                            record.ruleVersion(),
                                            record.updatedAt());
                                })
                        .toList();
        return new Page(items, matches.count(userId), page, size);
    }
}
