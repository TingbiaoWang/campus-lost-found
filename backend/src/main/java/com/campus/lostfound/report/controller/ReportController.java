package com.campus.lostfound.report.controller;

import com.campus.lostfound.report.dto.*;
import com.campus.lostfound.report.model.*;
import com.campus.lostfound.report.service.ReportService;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping
    public ReportPage list(
            @RequestParam(required = false) ReportType type,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(defaultValue = "") String query,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    LocalDateTime end,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size) {
        return reports.list(
                null,
                ReportStatus.PUBLISHED,
                type,
                categoryId,
                locationId,
                query,
                start,
                end,
                page,
                size,
                false);
    }

    @GetMapping("/mine")
    public ReportPage mine(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(required = false) ReportType type,
            @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication auth) {
        return reports.list(
                actor(auth), status, type, null, null, query, null, null, page, size, true);
    }

    @GetMapping("/summary")
    public ReportSummary summary() {
        return reports.summary();
    }

    @GetMapping("/{id}")
    public ReportView detail(@PathVariable long id, Authentication auth) {
        return reports.detail(id, actor(auth), admin(auth));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ReportView create(
            @Valid @RequestPart("report") ReportRequest body,
            @RequestPart(value = "photos", required = false) List<MultipartFile> files,
            Authentication auth) {
        return reports.create(actor(auth), body, files);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ReportView update(
            @PathVariable long id,
            @Valid @RequestPart("report") ReportRequest body,
            @RequestPart(value = "photos", required = false) List<MultipartFile> files,
            Authentication auth) {
        return reports.update(id, actor(auth), body, files);
    }

    @PostMapping("/{id}/withdraw")
    public void withdraw(@PathVariable long id, Authentication auth) {
        reports.withdraw(id, actor(auth));
    }

    @GetMapping("/photos/{id}")
    public ResponseEntity<byte[]> photo(@PathVariable long id, Authentication auth) {
        var image = reports.photo(id, actor(auth), admin(auth));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(CacheControl.noStore())
                .body(image.data());
    }

    private long actor(Authentication auth) {
        return (Long) auth.getPrincipal();
    }

    private boolean admin(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
