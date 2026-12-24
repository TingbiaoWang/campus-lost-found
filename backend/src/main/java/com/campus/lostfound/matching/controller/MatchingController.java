package com.campus.lostfound.matching.controller;

import com.campus.lostfound.matching.dto.CategoryRuleView;
import com.campus.lostfound.matching.dto.MatchingRule;
import com.campus.lostfound.matching.service.MatchingRefreshService;
import com.campus.lostfound.matching.service.MatchingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class MatchingController {
    private final MatchingService matching;
    private final MatchingRefreshService refresh;

    public MatchingController(MatchingService matching, MatchingRefreshService refresh) {
        this.matching = matching;
        this.refresh = refresh;
    }

    @GetMapping("/api/matches")
    public MatchingService.Page list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication auth) {
        return matching.list((Long) auth.getPrincipal(), page, size);
    }

    @PostMapping("/api/matches/refresh")
    public void refresh(Authentication auth) {
        refresh.refreshOwned((Long) auth.getPrincipal());
    }

    @GetMapping("/api/admin/matching-rules")
    public List<CategoryRuleView> rules() {
        return matching.rules();
    }

    @PutMapping("/api/admin/matching-rules/{id}")
    public void update(@PathVariable long id, @Valid @RequestBody MatchingRule rule) {
        matching.saveRule(id, rule);
    }
}
