package com.campus.lostfound.report.dto;

import com.campus.lostfound.report.model.ReportType;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;

public record ReportRequest(
        @NotNull(message = "请选择信息类型") ReportType type,
        @NotBlank(message = "请输入物品名称") @Size(max = 100) String title,
        @NotNull(message = "请选择物品类别") Long categoryId,
        @NotNull(message = "请选择校园地点") Long locationId,
        @NotNull(message = "请选择发生时间") LocalDateTime occurredAt,
        LocalDateTime occurredAtStart,
        @Size(max = 50) String color,
        @Size(max = 100) String brand,
        @NotBlank(message = "请输入物品描述") @Size(max = 2000) String description,
        @Size(max = 1000) String privateFeature,
        @Size(max = 5) List<Long> retainedPhotoIds) {}
