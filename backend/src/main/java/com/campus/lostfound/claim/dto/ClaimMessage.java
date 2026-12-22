package com.campus.lostfound.claim.dto;

import java.time.LocalDateTime;

public record ClaimMessage(
        long id, long senderId, String senderName, String content, LocalDateTime createdAt) {}
