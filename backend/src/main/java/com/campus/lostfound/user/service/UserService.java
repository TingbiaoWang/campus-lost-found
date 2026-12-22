package com.campus.lostfound.user.service;

import com.campus.lostfound.user.dto.UserView;
import com.campus.lostfound.user.model.UserAccount;
import com.campus.lostfound.user.repository.UserRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final RegistrationEmailService registrationEmail;

    public UserService(
            UserRepository users,
            PasswordEncoder encoder,
            RegistrationEmailService registrationEmail) {
        this.users = users;
        this.encoder = encoder;
        this.registrationEmail = registrationEmail;
    }

    public UserAccount get(long id) {
        return users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在"));
    }

    public UserAccount authenticate(String username, String password) {
        UserAccount account = users.findByUsername(username.strip()).orElse(null);
        if (account == null || !encoder.matches(password, account.passwordHash()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        if (!account.enabled()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "该账户已停用");
        return account;
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public UserAccount register(
            String username, String password, String email, String verificationCode) {
        validatePassword(password);
        registrationEmail.verify(email, verificationCode);
        UserAccount account = create(username, password, username, email, "USER", true);
        registrationEmail.consume(email);
        return account;
    }

    public UserAccount create(
            String username,
            String password,
            String name,
            String email,
            String role,
            boolean enabled) {
        validateRole(role);
        validatePassword(password);
        users.create(username.trim(), encoder.encode(password), name.trim(), email, role, enabled);
        return users.findByUsername(username.trim()).orElseThrow();
    }

    public record Page(List<UserView> items, long total, int page, int size) {}

    public Page search(String query, int page, int size) {
        return new Page(
                users.search(query, page, size).stream().map(UserAccount::view).toList(),
                users.count(query),
                page,
                size);
    }

    @Transactional
    public UserAccount update(
            long id,
            long actorId,
            String username,
            String name,
            String email,
            String role,
            boolean enabled,
            String password) {
        get(id);
        validateRole(role);
        if (id == actorId && (!enabled || !role.equals("ADMIN")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "不能停用自己的账户或取消自己的管理员权限");
        users.update(id, username.trim(), name.trim(), email, role, enabled);
        if (password != null && !password.isBlank()) {
            validatePassword(password);
            users.updatePassword(id, encoder.encode(password));
        }
        return get(id);
    }

    public UserAccount updateProfile(long id, String name, String email) {
        users.updateProfile(id, name.trim(), email);
        return get(id);
    }

    public void changePassword(long id, String oldPassword, String newPassword) {
        UserAccount account = get(id);
        if (!encoder.matches(oldPassword, account.passwordHash()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "原密码不正确");
        validatePassword(newPassword);
        users.updatePassword(id, encoder.encode(newPassword));
    }

    private void validateRole(String role) {
        if (!List.of("USER", "ADMIN").contains(role))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "无效的角色");
    }

    private void validatePassword(String password) {
        if (password == null
                || password.length() < 8
                || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "密码须至少8个字符且不超过72字节");
    }
}
