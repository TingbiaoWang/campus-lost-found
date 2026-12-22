package com.campus.lostfound.claim.model;

import java.time.LocalDateTime;

public record ClaimApplication(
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
        ClaimStatus status,
        String responseReason,
        String handoverLocation,
        LocalDateTime handoverAt,
        boolean claimantConfirmed,
        boolean finderConfirmed,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
    public boolean participant(long actorId) {
        return claimantId == actorId || finderId == actorId;
    }

    public long other(long actorId) {
        return actorId == claimantId ? finderId : claimantId;
    }
}
