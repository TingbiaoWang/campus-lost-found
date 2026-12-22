package com.campus.lostfound.report.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DictionaryRequest(
        @NotBlank(message = "请输入名称") @Size(max = 80, message = "名称不能超过80个字符") String name,
        Long parentId,
        boolean enabled) {}
