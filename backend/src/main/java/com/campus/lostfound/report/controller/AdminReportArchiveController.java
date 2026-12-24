package com.campus.lostfound.report.controller;

import com.campus.lostfound.report.dto.ReportArchiveRequest;
import com.campus.lostfound.report.service.ReportArchiveService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/archive")
public class AdminReportArchiveController {
    private final ReportArchiveService archive;

    public AdminReportArchiveController(ReportArchiveService archive) {
        this.archive = archive;
    }

    @GetMapping
    public ReportArchiveService.Page list(
            @RequestParam(defaultValue = "false") boolean archived,
            @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return archive.list(archived, query, page, size);
    }

    @PostMapping("/{id}")
    public void archive(
            @PathVariable long id,
            @Valid @RequestBody ReportArchiveRequest body,
            Authentication auth) {
        archive.archive(id, (Long) auth.getPrincipal(), body.reason());
    }

    @PostMapping("/{id}/restore")
    public void restore(
            @PathVariable long id,
            @Valid @RequestBody ReportArchiveRequest body,
            Authentication auth) {
        archive.restore(id, (Long) auth.getPrincipal(), body.reason());
    }
}
