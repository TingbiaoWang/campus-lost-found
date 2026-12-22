package com.campus.lostfound.user.dto;

import jakarta.validation.constraints.*;

public record PasswordRequest(
        @NotBlank(message = "请输入原密码") String oldPassword,
        @NotBlank(message = "请输入新密码") String newPassword) {}
