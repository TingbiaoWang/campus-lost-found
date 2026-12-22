package com.campus.lostfound.claim.dto;

import jakarta.validation.constraints.Size;

public record ClaimReason(@Size(max = 500) String reason) {}
