package com.campus.lostfound.user.dto;

import jakarta.validation.constraints.*;

public record LoginRequest(
        @NotBlank(message = "请输入用户名") String username,
        @NotBlank(message = "请输入密码") String password) {}
