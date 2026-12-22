package com.campus.lostfound.report.controller;

import com.campus.lostfound.report.dto.ReportPage;
import com.campus.lostfound.report.dto.ReviewRequest;
import com.campus.lostfound.report.model.ReportStatus;
import com.campus.lostfound.report.model.ReportType;
import com.campus.lostfound.report.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/reports")
public class AdminReportController {
    private final ReportService reports;

    public AdminReportController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping
    public ReportPage list(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(required = false) ReportType type,
            @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return reports.list(null, status, type, null, null, query, null, null, page, size, true);
    }

    @PostMapping("/{id}/review")
    public void review(
            @PathVariable long id, @Valid @RequestBody ReviewRequest body, Authentication auth) {
        reports.review(id, (Long) auth.getPrincipal(), body);
    }

    @GetMapping("/logs")
    public ReportService.LogPage logs(
            @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return reports.logs(query, page, size);
    }
}
