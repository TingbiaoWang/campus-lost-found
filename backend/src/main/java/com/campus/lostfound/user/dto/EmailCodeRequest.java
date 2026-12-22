package com.campus.lostfound.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Locale;

public record EmailCodeRequest(
        @NotBlank(message = "请输入邮箱") @Email(message = "邮箱格式不正确") @Size(max = 150) String email) {
    public EmailCodeRequest {
        if (email != null) {
            email = email.strip().toLowerCase(Locale.ROOT);
        }
    }
}
