package com.campus.lostfound.report.service;

import com.campus.lostfound.report.dto.ReportArchiveView;
import com.campus.lostfound.report.model.ItemReport;
import com.campus.lostfound.report.model.ReportStatus;
import com.campus.lostfound.report.repository.ReportArchiveRepository;
import com.campus.lostfound.report.repository.ReportRepository;
import java.util.EnumSet;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReportArchiveService {
    private static final EnumSet<ReportStatus> ENDED =
            EnumSet.of(ReportStatus.COMPLETED, ReportStatus.REJECTED, ReportStatus.WITHDRAWN);
    private final ReportArchiveRepository archive;
    private final ReportRepository reports;

    public record Page(List<ReportArchiveView> items, long total, int page, int size) {}

    public ReportArchiveService(ReportArchiveRepository archive, ReportRepository reports) {
        this.archive = archive;
        this.reports = reports;
    }

    @Transactional(readOnly = true)
    public Page list(boolean archived, String query, int page, int size) {
        if (page < 1 || size < 1 || size > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "分页参数无效");
        return new Page(
                archive.list(archived, query, page, size),
                archive.count(archived, query),
                page,
                size);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void archive(long id, long actorId, String reason) {
        ItemReport report = lock(id);
        if (!ENDED.contains(report.status())) throw conflict("仅已归还、已驳回或已撤回的记录可以归档");
        change(report, actorId, ReportStatus.ARCHIVED, reason);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void restore(long id, long actorId, String reason) {
        ItemReport report = lock(id);
        if (report.status() != ReportStatus.ARCHIVED) throw conflict("仅能恢复已归档的记录");
        ReportStatus previous =
                archive.previousStatus(id)
                        .filter(ENDED::contains)
                        .orElseThrow(() -> conflict("未找到可恢复的归档记录"));
        change(report, actorId, previous, reason);
    }

    private void change(ItemReport report, long actorId, ReportStatus target, String reason) {
        reports.status(report.id(), target, report.reviewReason());
        reports.log(report.id(), actorId, report.status(), target, reason.strip());
    }

    private ItemReport lock(long id) {
        return reports.lock(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "信息不存在"));
    }

    private ResponseStatusException conflict(String reason) {
        return new ResponseStatusException(HttpStatus.CONFLICT, reason);
    }
}
