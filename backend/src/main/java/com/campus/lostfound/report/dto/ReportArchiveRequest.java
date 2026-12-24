package com.campus.lostfound.report.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReportArchiveRequest(
        @NotBlank(message = "请填写操作原因") @Size(max = 500, message = "操作原因不能超过500个字符")
                String reason) {}
