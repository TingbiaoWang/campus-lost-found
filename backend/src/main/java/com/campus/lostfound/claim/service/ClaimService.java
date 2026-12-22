package com.campus.lostfound.claim.service;

import com.campus.lostfound.claim.dto.*;
import com.campus.lostfound.claim.model.*;
import com.campus.lostfound.claim.repository.ClaimRepository;
import com.campus.lostfound.notification.service.NotificationService;
import com.campus.lostfound.report.model.*;
import com.campus.lostfound.report.repository.ReportRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ClaimService {
    private final ClaimRepository claims;
    private final ReportRepository reports;
    private final NotificationService notifications;

    public ClaimService(
            ClaimRepository claims, ReportRepository reports, NotificationService notifications) {
        this.claims = claims;
        this.reports = reports;
        this.notifications = notifications;
    }

    public record Page(List<ClaimView> items, long total, int page, int size) {}

    public Page list(Long actorId, ClaimStatus status, int page, int size) {
        if (page < 1 || size < 1 || size > 100) throw bad("分页参数无效");
        return new Page(
                claims.list(actorId, status, page, size).stream().map(ClaimView::from).toList(),
                claims.count(actorId, status),
                page,
                size);
    }

    public ClaimView detail(long id, long actorId, boolean admin) {
        ClaimApplication claim = get(id);
        requireAccess(claim, actorId, admin);
        String verificationFeature = null;
        if (claim.finderId() == actorId || (admin && claim.status() == ClaimStatus.DISPUTED)) {
            verificationFeature =
                    reports.find(claim.foundReportId())
                            .map(ItemReport::privateFeature)
                            .orElse(null);
        }
        return ClaimView.from(claim, verificationFeature);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ClaimView create(long actorId, ClaimRequest body) {
        Map<Long, ItemReport> locked = lockReports(body.foundReportId(), body.lostReportId());
        ItemReport found = locked.get(body.foundReportId());
        if (found.type() != ReportType.FOUND || found.status() != ReportStatus.PUBLISHED)
            throw conflict("该拾物信息当前不可认领");
        if (found.ownerId() == actorId) throw bad("不能认领自己发布的物品");
        if (body.lostReportId() != null) {
            ItemReport lost = locked.get(body.lostReportId());
            if (lost.ownerId() != actorId
                    || lost.type() != ReportType.LOST
                    || lost.status() != ReportStatus.PUBLISHED) throw bad("只能关联自己的有效寻物信息");
        }
        if (claims.hasOpenApplication(found.id(), actorId)) throw conflict("已有进行中的认领申请");
        long id = claims.create(found.id(), body.lostReportId(), actorId, body.proof().strip());
        claims.log(id, actorId, "APPLY", null, ClaimStatus.PENDING, "提交认领证明");
        notifications.send(
                found.ownerId(),
                "CLAIM",
                "新的认领申请",
                "有人申请认领“" + found.title() + "”。",
                claimPath(id));
        return ClaimView.from(get(id));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void decide(long id, long actorId, ClaimDecision body) {
        ClaimApplication claim = lockClaimAndReports(id);
        if (claim.finderId() != actorId) throw forbidden("只有拾获者可以审核申请");
        requireStatus(claim, ClaimStatus.PENDING);
        if (!body.accepted()) {
            String reason = requiredReason(body.reason(), "请填写拒绝原因");
            change(claim, actorId, ClaimStatus.REJECTED, "REJECT", reason);
            notifyClaimant(claim, "认领申请未通过", "拾获者已拒绝认领申请。");
            return;
        }
        String location = requiredReason(body.handoverLocation(), "请填写交接地点");
        if (body.handoverAt() == null
                || body.handoverAt().isBefore(LocalDateTime.now(ZoneId.of("Asia/Shanghai"))))
            throw bad("请选择未来的交接时间");
        List<ItemReport> relatedReports = associatedReports(claim);
        for (ItemReport report : relatedReports) {
            if (report.status() != ReportStatus.PUBLISHED) throw conflict("关联物品已不可交接");
            reportStatus(report, actorId, ReportStatus.HANDOVER, "认领申请已接受");
        }
        claims.accept(id, location, body.handoverAt());
        claims.log(id, actorId, "ACCEPT", claim.status(), ClaimStatus.ACCEPTED, "约定交接");
        for (ItemReport report : relatedReports) {
            closePendingForReport(report.id(), actorId, "已有认领申请进入交接", id);
        }
        notifyClaimant(claim, "认领申请已通过", "请查看约定的交接地点和时间。");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancel(long id, long actorId, ClaimReason body) {
        ClaimApplication claim = lockClaimAndReports(id);
        requireAccess(claim, actorId, false);
        if (claim.status() != ClaimStatus.PENDING && claim.status() != ClaimStatus.ACCEPTED)
            throw conflict("当前申请不能取消");
        if (claim.status() == ClaimStatus.PENDING && claim.claimantId() != actorId)
            throw forbidden("待审核申请只能由申请人取消");
        if (claim.claimantConfirmed() || claim.finderConfirmed()) throw conflict("已有一方确认交接，请提交争议");
        String reason = requiredReason(body.reason(), "请填写取消原因");
        if (claim.status() == ClaimStatus.ACCEPTED) restoreReports(claim, actorId, reason);
        change(claim, actorId, ClaimStatus.CANCELLED, "CANCEL", reason);
        notifications.send(
                claim.other(actorId),
                "CLAIM",
                "认领申请已取消",
                "与“" + claim.foundTitle() + "”有关的申请已取消。",
                claimPath(id));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void confirm(long id, long actorId) {
        ClaimApplication claim = lockClaimAndReports(id);
        requireAccess(claim, actorId, false);
        if (claim.status() == ClaimStatus.COMPLETED) return;
        requireStatus(claim, ClaimStatus.ACCEPTED);
        boolean claimant = actorId == claim.claimantId();
        if (claimant ? claim.claimantConfirmed() : claim.finderConfirmed()) return;
        claims.confirm(id, claimant);
        claims.log(id, actorId, "CONFIRM", claim.status(), claim.status(), "确认实际交接");
        if (claimant ? claim.finderConfirmed() : claim.claimantConfirmed()) {
            complete(claim, actorId, "双方已确认交接");
        } else
            notifications.send(
                    claim.other(actorId), "CLAIM", "等待交接确认", "对方已确认交接，请核实后确认。", claimPath(id));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void dispute(long id, long actorId, ClaimReason body) {
        ClaimApplication claim = lockClaimAndReports(id);
        requireAccess(claim, actorId, false);
        requireStatus(claim, ClaimStatus.ACCEPTED);
        change(
                claim,
                actorId,
                ClaimStatus.DISPUTED,
                "DISPUTE",
                requiredReason(body.reason(), "请填写争议说明"));
        notifications.send(
                claim.other(actorId), "CLAIM", "认领交接存在争议", "管理员将处理该交接争议。", claimPath(id));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void resolve(long id, long adminId, boolean completed, ClaimReason body) {
        ClaimApplication claim = lockClaimAndReports(id);
        requireStatus(claim, ClaimStatus.DISPUTED);
        String reason = requiredReason(body.reason(), "请填写处理依据");
        if (completed) complete(claim, adminId, reason);
        else {
            restoreReports(claim, adminId, reason);
            change(claim, adminId, ClaimStatus.CANCELLED, "RESOLVE", reason);
            notifyBoth(claim, "交接争议已处理", "管理员已取消此次交接。");
        }
    }

    public List<ClaimMessage> messages(long id, long actorId, boolean admin) {
        ClaimApplication claim = get(id);
        requireAccess(claim, actorId, admin);
        return claims.messages(id);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void message(long id, long actorId, ClaimMessageRequest body) {
        ClaimApplication claim = lockClaimAndReports(id);
        requireAccess(claim, actorId, false);
        if (!List.of(ClaimStatus.PENDING, ClaimStatus.ACCEPTED, ClaimStatus.DISPUTED)
                .contains(claim.status())) throw conflict("此申请已结束");
        claims.addMessage(id, actorId, body.content().strip());
        notifications.send(
                claim.other(actorId),
                "CLAIM",
                "认领留言",
                "对方在“" + claim.foundTitle() + "”的认领申请中留言。",
                claimPath(id));
    }

    // Caller has locked the affected report. Pending applications are invalid after its publication
    // changes.
    public void closePendingForReport(long reportId, long actorId, String reason, Long exceptId) {
        for (ClaimApplication pending : claims.pendingForReport(reportId)) {
            if (exceptId != null && pending.id() == exceptId) continue;
            ClaimApplication current = claims.lock(pending.id()).orElseThrow(() -> notFound());
            if (current.status() != ClaimStatus.PENDING) continue;
            change(current, actorId, ClaimStatus.CANCELLED, "REPORT_CHANGED", reason);
            notifyBoth(current, "认领申请已关闭", reason);
        }
    }

    private void complete(ClaimApplication claim, long actorId, String reason) {
        for (ItemReport report : associatedReports(claim)) {
            if (report.status() != ReportStatus.HANDOVER) throw conflict("关联物品状态异常，无法完成交接");
            reportStatus(report, actorId, ReportStatus.COMPLETED, reason);
            closePendingForReport(report.id(), actorId, "物品已完成认领", claim.id());
        }
        change(claim, actorId, ClaimStatus.COMPLETED, "COMPLETE", reason);
        notifyBoth(claim, "认领完成", "“" + claim.foundTitle() + "”的交接已完成。");
    }

    private void restoreReports(ClaimApplication claim, long actorId, String reason) {
        for (ItemReport report : associatedReports(claim)) {
            if (report.status() != ReportStatus.HANDOVER) throw conflict("关联物品状态异常");
            reportStatus(report, actorId, ReportStatus.PUBLISHED, reason);
        }
    }

    private void reportStatus(ItemReport report, long actorId, ReportStatus next, String reason) {
        reports.status(report.id(), next, null);
        reports.log(report.id(), actorId, report.status(), next, reason);
    }

    private void change(
            ClaimApplication claim, long actorId, ClaimStatus next, String action, String reason) {
        claims.status(claim.id(), next, reason);
        claims.log(claim.id(), actorId, action, claim.status(), next, reason);
    }

    private List<ItemReport> associatedReports(ClaimApplication claim) {
        List<ItemReport> result = new ArrayList<>();
        result.add(reports.find(claim.foundReportId()).orElseThrow(() -> notFound()));
        if (claim.lostReportId() != null)
            result.add(reports.find(claim.lostReportId()).orElseThrow(() -> notFound()));
        return result;
    }

    private Map<Long, ItemReport> lockReports(long foundId, Long lostId) {
        SortedSet<Long> ids = new TreeSet<>();
        ids.add(foundId);
        if (lostId != null) ids.add(lostId);
        Map<Long, ItemReport> result = new HashMap<>();
        for (Long id : ids)
            result.put(
                    id,
                    reports.lock(id)
                            .orElseThrow(
                                    () ->
                                            new ResponseStatusException(
                                                    HttpStatus.NOT_FOUND, "关联物品不存在")));
        return result;
    }

    private ClaimApplication lockClaimAndReports(long id) {
        ClaimApplication claim = get(id);
        lockReports(claim.foundReportId(), claim.lostReportId());
        return claims.lock(id).orElseThrow(() -> notFound());
    }

    private ClaimApplication get(long id) {
        return claims.find(id).orElseThrow(() -> notFound());
    }

    private void requireAccess(ClaimApplication claim, long actorId, boolean admin) {
        if (!claim.participant(actorId) && !(admin && claim.status() == ClaimStatus.DISPUTED)) {
            throw notFound();
        }
    }

    private void requireStatus(ClaimApplication claim, ClaimStatus status) {
        if (claim.status() != status) throw conflict("申请状态已变化，请刷新重试");
    }

    private void notifyClaimant(ClaimApplication claim, String title, String content) {
        notifications.send(claim.claimantId(), "CLAIM", title, content, claimPath(claim.id()));
    }

    private void notifyBoth(ClaimApplication claim, String title, String content) {
        notifyClaimant(claim, title, content);
        notifications.send(claim.finderId(), "CLAIM", title, content, claimPath(claim.id()));
    }

    private String claimPath(long id) {
        return "/claims?id=" + id;
    }

    private String requiredReason(String value, String message) {
        if (value == null || value.isBlank()) throw bad(message);
        return value.strip();
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "认领申请不存在");
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
