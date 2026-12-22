package com.campus.lostfound.claim.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record ClaimDecision(
        @NotNull(message = "请选择审核结果") Boolean accepted,
        @Size(max = 500) String reason,
        @Size(max = 150) String handoverLocation,
        LocalDateTime handoverAt) {}
