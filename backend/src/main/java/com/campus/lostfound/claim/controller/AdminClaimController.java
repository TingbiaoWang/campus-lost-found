package com.campus.lostfound.claim.controller;

import com.campus.lostfound.claim.dto.*;
import com.campus.lostfound.claim.model.ClaimStatus;
import com.campus.lostfound.claim.service.ClaimService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/claims")
public class AdminClaimController {
    private final ClaimService claims;

    public AdminClaimController(ClaimService claims) {
        this.claims = claims;
    }

    @GetMapping
    public ClaimService.Page disputes(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return claims.list(null, ClaimStatus.DISPUTED, page, size);
    }

    @GetMapping("/{id}")
    public ClaimView detail(@PathVariable long id, Authentication auth) {
        return claims.detail(id, (Long) auth.getPrincipal(), true);
    }

    @GetMapping("/{id}/messages")
    public List<ClaimMessage> messages(@PathVariable long id, Authentication auth) {
        return claims.messages(id, (Long) auth.getPrincipal(), true);
    }

    @PostMapping("/{id}/resolve")
    public void resolve(
            @PathVariable long id,
            @RequestParam boolean completed,
            @Valid @RequestBody ClaimReason body,
            Authentication auth) {
        claims.resolve(id, (Long) auth.getPrincipal(), completed, body);
    }
}
