package com.campus.lostfound.user.dto;

final class UsernameRules {
    static final int MAX_LENGTH = 50;
    static final String PATTERN = "(?s)(?=.*\\p{L}).{2,}";
    static final String INVALID_MESSAGE = "用户名至少2个字符，且须包含文字或字母";
    static final String LENGTH_MESSAGE = "用户名不能超过50个字符";

    private UsernameRules() {}
}
