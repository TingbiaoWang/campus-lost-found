package com.campus.lostfound.report.service;

import com.campus.lostfound.claim.service.ClaimService;
import com.campus.lostfound.matching.service.MatchingService;
import com.campus.lostfound.notification.service.NotificationService;
import com.campus.lostfound.report.dto.*;
import com.campus.lostfound.report.model.*;
import com.campus.lostfound.report.repository.ReportRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReportService {
    private final ReportRepository reports;
    private final DictionaryService dictionaries;
    private final ReportPhotoService photos;
    private final ClaimService claims;
    private final MatchingService matches;
    private final NotificationService notifications;

    public ReportService(
            ReportRepository reports,
            DictionaryService dictionaries,
            ReportPhotoService photos,
            ClaimService claims,
            MatchingService matches,
            NotificationService notifications) {
        this.reports = reports;
        this.dictionaries = dictionaries;
        this.photos = photos;
        this.claims = claims;
        this.matches = matches;
        this.notifications = notifications;
    }

    public ReportPage list(
            Long ownerId,
            ReportStatus status,
            ReportType type,
            Long categoryId,
            Long locationId,
            String query,
            LocalDateTime start,
            LocalDateTime end,
            int page,
            int size,
            boolean includePrivate) {
        if (page < 1 || size < 1 || size > 100) throw bad("分页参数无效");
        if (start != null && end != null && start.isAfter(end)) throw bad("开始时间不能晚于结束时间");
        List<Long> locationIds =
                locationId == null ? null : dictionaries.locationDescendants(locationId);
        var result =
                reports.search(
                        ownerId,
                        status,
                        type,
                        categoryId,
                        locationIds,
                        query,
                        start,
                        end,
                        page,
                        size);
        return new ReportPage(
                result.items().stream().map(report -> view(report, includePrivate)).toList(),
                result.total(),
                page,
                size);
    }

    public ReportView detail(long id, long actorId, boolean admin) {
        ItemReport report = get(id);
        requireVisible(report, actorId, admin);
        return view(report, admin || report.ownerId() == actorId);
    }

    public ReportSummary summary() {
        var recent =
                reports.search(
                        null, ReportStatus.PUBLISHED, null, null, null, null, null, null, 1, 5);
        return new ReportSummary(
                reports.count(ReportType.LOST, ReportStatus.PUBLISHED),
                reports.count(ReportType.FOUND, ReportStatus.PUBLISHED),
                reports.count(ReportType.FOUND, ReportStatus.COMPLETED),
                recent.items().stream().map(report -> view(report, false)).toList());
    }

    public record LogPage(List<ReportLogView> items, long total, int page, int size) {}

    public LogPage logs(String query, int page, int size) {
        if (page < 1 || size < 1 || size > 100) throw bad("分页参数无效");
        return new LogPage(reports.logs(query, page, size), reports.countLogs(query), page, size);
    }

    @Transactional
    public ReportView create(long actorId, ReportRequest body, List<MultipartFile> files) {
        validate(body);
        if (body.retainedPhotoIds() != null && !body.retainedPhotoIds().isEmpty())
            throw bad("新发布的信息不能引用已有图片");
        checkPhotoCount(0, files);
        List<byte[]> images = photos.prepare(files);
        long id = reports.create(actorId, body);
        for (byte[] image : images) reports.addPhoto(id, "image/jpeg", image);
        reports.log(id, actorId, null, ReportStatus.PENDING, "提交审核");
        return view(get(id), true);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReportView update(long id, long actorId, ReportRequest body, List<MultipartFile> files) {
        ItemReport report = lock(id);
        requireOwner(report, actorId);
        requireEditable(report);
        validate(body);
        List<Long> existing = reports.photoIds(id);
        List<Long> retained = body.retainedPhotoIds() == null ? List.of() : body.retainedPhotoIds();
        if (!existing.containsAll(retained) || new HashSet<>(retained).size() != retained.size())
            throw bad("保留的图片无效");
        checkPhotoCount(retained.size(), files);
        List<byte[]> images = photos.prepare(files);
        reports.update(id, body);
        matches.invalidateReport(id);
        claims.closePendingForReport(id, actorId, "物品信息已修改，审核通过后可重新申请认领", null);
        for (Long photoId : existing)
            if (!retained.contains(photoId)) reports.removePhoto(id, photoId);
        for (byte[] image : images) reports.addPhoto(id, "image/jpeg", image);
        reports.log(id, actorId, report.status(), ReportStatus.PENDING, "修改后重新提交审核");
        return view(get(id), true);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void withdraw(long id, long actorId) {
        ItemReport report = lock(id);
        requireOwner(report, actorId);
        if (report.status() != ReportStatus.PUBLISHED && report.status() != ReportStatus.PENDING)
            throw conflict("当前状态不能撤回");
        reports.status(id, ReportStatus.WITHDRAWN, null);
        matches.invalidateReport(id);
        claims.closePendingForReport(id, actorId, "物品信息已撤回", null);
        reports.log(id, actorId, report.status(), ReportStatus.WITHDRAWN, "发布者撤回");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void review(long id, long actorId, ReviewRequest body) {
        ItemReport report = lock(id);
        if (report.status() != ReportStatus.PENDING) throw conflict("该信息已处理，请刷新列表");
        if (body.status() != ReportStatus.PUBLISHED && body.status() != ReportStatus.REJECTED)
            throw bad("审核结果无效");
        String reason = body.reason() == null ? "" : body.reason().strip();
        if (body.status() == ReportStatus.REJECTED && reason.isEmpty()) throw bad("请填写驳回原因");
        if (body.status() == ReportStatus.PUBLISHED) {
            dictionaries.requireActive(report.categoryId(), DictionaryType.CATEGORY);
            dictionaries.requireActive(report.locationId(), DictionaryType.LOCATION);
        }
        reports.status(id, body.status(), reason.isEmpty() ? null : reason);
        reports.log(id, actorId, report.status(), body.status(), reason);
        boolean approved = body.status() == ReportStatus.PUBLISHED;
        notifications.send(
                report.ownerId(),
                "REVIEW",
                approved ? "发布审核通过" : "发布审核未通过",
                "物品信息“" + report.title() + "”" + (approved ? "已公开。" : "未通过审核，请查看驳回原因。"),
                "/my-reports");
    }

    public ReportRepository.Photo photo(long id, long actorId, boolean admin) {
        var photo =
                reports.photo(id)
                        .orElseThrow(
                                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "图片不存在"));
        requireVisible(get(photo.reportId()), actorId, admin);
        return photo;
    }

    private void validate(ReportRequest request) {
        dictionaries.requireActive(request.categoryId(), DictionaryType.CATEGORY);
        dictionaries.requireActive(request.locationId(), DictionaryType.LOCATION);
        if (request.occurredAt()
                .isAfter(LocalDateTime.now(ZoneId.of("Asia/Shanghai")).plusMinutes(5)))
            throw bad("发生时间不能晚于当前时间");
        LocalDateTime start = request.occurredAtStart();
        if (start != null) {
            if (request.type() != ReportType.LOST) throw bad("拾物信息请填写实际拾获时间");
            if (!start.isBefore(request.occurredAt())) throw bad("最早遗失时间必须早于最晚遗失时间");
            if (Duration.between(start, request.occurredAt()).compareTo(Duration.ofDays(7)) > 0)
                throw bad("遗失时间区间最长为7天");
        }
    }

    private void checkPhotoCount(int retained, List<MultipartFile> files) {
        if (retained + (files == null ? 0 : files.size()) > 5) throw bad("最多上传5张图片");
    }

    private ReportView view(ItemReport report, boolean includePrivate) {
        return report.view(includePrivate, reports.photoIds(report.id()));
    }

    private ItemReport get(long id) {
        return reports.find(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "信息不存在"));
    }

    private ItemReport lock(long id) {
        return reports.lock(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "信息不存在"));
    }

    private void requireOwner(ItemReport report, long actorId) {
        if (report.ownerId() != actorId)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只能操作自己的发布信息");
    }

    private void requireVisible(ItemReport report, long actorId, boolean admin) {
        if (!admin && report.ownerId() != actorId && report.status() != ReportStatus.PUBLISHED)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "信息不存在或尚未公开");
    }

    private void requireEditable(ItemReport report) {
        if (List.of(ReportStatus.HANDOVER, ReportStatus.COMPLETED, ReportStatus.ARCHIVED)
                .contains(report.status())) throw conflict("当前状态不能修改");
    }

    private ResponseStatusException bad(String reason) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, reason);
    }

    private ResponseStatusException conflict(String reason) {
        return new ResponseStatusException(HttpStatus.CONFLICT, reason);
    }
}
