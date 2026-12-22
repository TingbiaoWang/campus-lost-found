package com.campus.lostfound.user.dto;

import jakarta.validation.constraints.*;

public record ProfileRequest(
        @NotBlank(message = "请输入姓名或昵称") @Size(max = 80) String displayName,
        @Email(message = "邮箱格式不正确") @Size(max = 150) String email) {}
