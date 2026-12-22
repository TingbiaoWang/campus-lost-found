package com.campus.lostfound.claim.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ClaimRequest(
        @NotNull Long foundReportId,
        Long lostReportId,
        @NotBlank(message = "请填写认领证明") @Size(max = 2000) String proof) {}
