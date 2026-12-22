package com.campus.lostfound.claim.dto;

import com.campus.lostfound.claim.model.ClaimApplication;
import com.campus.lostfound.claim.model.ClaimStatus;
import java.time.LocalDateTime;

public record ClaimView(
        long id,
        long foundReportId,
        Long lostReportId,
        long claimantId,
        long finderId,
        String foundTitle,
        String lostTitle,
        String claimantName,
        String finderName,
        String proof,
        String finderVerificationFeature,
        ClaimStatus status,
        String responseReason,
        String handoverLocation,
        LocalDateTime handoverAt,
        boolean claimantConfirmed,
        boolean finderConfirmed,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
    public static ClaimView from(ClaimApplication c) {
        return from(c, null);
    }

    public static ClaimView from(ClaimApplication c, String finderVerificationFeature) {
        return new ClaimView(
                c.id(),
                c.foundReportId(),
                c.lostReportId(),
                c.claimantId(),
                c.finderId(),
                c.foundTitle(),
                c.lostTitle(),
                c.claimantName(),
                c.finderName(),
                c.proof(),
                finderVerificationFeature,
                c.status(),
                c.responseReason(),
                c.handoverLocation(),
                c.handoverAt(),
                c.claimantConfirmed(),
                c.finderConfirmed(),
                c.createdAt(),
                c.updatedAt());
    }
}
