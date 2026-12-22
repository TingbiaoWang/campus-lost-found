package com.campus.lostfound.report.dto;

import com.campus.lostfound.report.model.ReportStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @NotNull(message = "请选择审核结果") ReportStatus status, @Size(max = 500) String reason) {}
