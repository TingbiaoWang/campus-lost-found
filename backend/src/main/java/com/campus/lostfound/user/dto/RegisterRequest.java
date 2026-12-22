package com.campus.lostfound.user.dto;

import jakarta.validation.constraints.*;
import java.util.Locale;

public record RegisterRequest(
        @NotBlank(message = "请输入用户名")
                @Size(max = UsernameRules.MAX_LENGTH, message = UsernameRules.LENGTH_MESSAGE)
                @Pattern(regexp = UsernameRules.PATTERN, message = UsernameRules.INVALID_MESSAGE)
                String username,
        @NotBlank(message = "请输入密码") String password,
        @NotBlank(message = "请输入邮箱") @Email(message = "邮箱格式不正确") @Size(max = 150) String email,
        @NotBlank(message = "请输入邮箱验证码") @Pattern(regexp = "[0-9]{6}", message = "验证码须为6位数字")
                String verificationCode) {
    public RegisterRequest {
        if (username != null) {
            username = username.strip();
        }
        if (email != null) {
            email = email.strip().toLowerCase(Locale.ROOT);
        }
        if (verificationCode != null) {
            verificationCode = verificationCode.strip();
        }
    }
}
