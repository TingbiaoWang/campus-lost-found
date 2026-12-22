package com.campus.lostfound.claim.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClaimMessageRequest(@NotBlank(message = "请输入留言") @Size(max = 1000) String content) {}
