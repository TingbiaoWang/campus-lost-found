package com.campus.lostfound.user.dto;

import jakarta.validation.constraints.*;

public record UserRequest(
        @NotBlank(message = "请输入用户名")
                @Size(max = UsernameRules.MAX_LENGTH, message = UsernameRules.LENGTH_MESSAGE)
                @Pattern(regexp = UsernameRules.PATTERN, message = UsernameRules.INVALID_MESSAGE)
                String username,
        @NotBlank(message = "请输入姓名或昵称") @Size(max = 80) String displayName,
        @Email(message = "邮箱格式不正确") @Size(max = 150) String email,
        @NotBlank(message = "请选择角色") String role,
        boolean enabled,
        String password) {
    public UserRequest {
        if (username != null) {
            username = username.strip();
        }
    }
}
