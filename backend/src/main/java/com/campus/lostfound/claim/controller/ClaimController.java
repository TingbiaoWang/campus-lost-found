package com.campus.lostfound.claim.controller;

import com.campus.lostfound.claim.dto.*;
import com.campus.lostfound.claim.model.ClaimStatus;
import com.campus.lostfound.claim.service.ClaimService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {
    private final ClaimService claims;

    public ClaimController(ClaimService claims) {
        this.claims = claims;
    }

    @GetMapping
    public ClaimService.Page list(
            @RequestParam(required = false) ClaimStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication auth) {
        return claims.list((Long) auth.getPrincipal(), status, page, size);
    }

    @PostMapping
    public ClaimView create(@Valid @RequestBody ClaimRequest body, Authentication auth) {
        return claims.create((Long) auth.getPrincipal(), body);
    }

    @GetMapping("/{id}")
    public ClaimView detail(@PathVariable long id, Authentication auth) {
        return claims.detail(id, (Long) auth.getPrincipal(), false);
    }

    @PostMapping("/{id}/decision")
    public void decide(
            @PathVariable long id, @Valid @RequestBody ClaimDecision body, Authentication auth) {
        claims.decide(id, (Long) auth.getPrincipal(), body);
    }

    @PostMapping("/{id}/cancel")
    public void cancel(
            @PathVariable long id, @Valid @RequestBody ClaimReason body, Authentication auth) {
        claims.cancel(id, (Long) auth.getPrincipal(), body);
    }

    @PostMapping("/{id}/confirm")
    public void confirm(@PathVariable long id, Authentication auth) {
        claims.confirm(id, (Long) auth.getPrincipal());
    }

    @PostMapping("/{id}/dispute")
    public void dispute(
            @PathVariable long id, @Valid @RequestBody ClaimReason body, Authentication auth) {
        claims.dispute(id, (Long) auth.getPrincipal(), body);
    }

    @GetMapping("/{id}/messages")
    public List<ClaimMessage> messages(@PathVariable long id, Authentication auth) {
        return claims.messages(id, (Long) auth.getPrincipal(), false);
    }

    @PostMapping("/{id}/messages")
    public void message(
            @PathVariable long id,
            @Valid @RequestBody ClaimMessageRequest body,
            Authentication auth) {
        claims.message(id, (Long) auth.getPrincipal(), body);
    }
}
