package com.campus.lostfound.user.service;

import com.campus.lostfound.user.repository.RegistrationEmailCodeRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RegistrationEmailService {
    private static final int COOLDOWN_SECONDS = 60;
    private static final int VALID_MINUTES = 10;
    private static final int MAX_ATTEMPTS = 5;
    private static final ZoneId TIME_ZONE = ZoneId.of("Asia/Shanghai");
    private final SecureRandom random = new SecureRandom();
    private final RegistrationEmailCodeRepository codes;
    private final JavaMailSender mailSender;
    private final PasswordEncoder encoder;
    private final String sender;
    private final String authorizationCode;

    public RegistrationEmailService(
            RegistrationEmailCodeRepository codes,
            JavaMailSender mailSender,
            PasswordEncoder encoder,
            @Value("${spring.mail.username}") String sender,
            @Value("${spring.mail.password:}") String authorizationCode) {
        this.codes = codes;
        this.mailSender = mailSender;
        this.encoder = encoder;
        this.sender = sender;
        this.authorizationCode = authorizationCode;
    }

    @Transactional
    public int sendCode(String email) {
        if (authorizationCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "邮箱发信服务尚未配置，请联系管理员");
        }
        codes.ensureEmail(email);
        var previous = codes.lock(email).orElseThrow();
        LocalDateTime now = LocalDateTime.now(TIME_ZONE);
        if (previous.sentAt() != null
                && now.isBefore(previous.sentAt().plusSeconds(COOLDOWN_SECONDS))) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "验证码发送过于频繁，请60秒后重试");
        }

        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(email);
        message.setSubject("校园失物招领系统 - 注册验证码");
        message.setText(
                "您好！您正在注册校园失物招领系统。\n\n您的验证码为：" + code + "\n\n验证码10分钟内有效，请勿向他人透露。如非本人操作，可忽略此邮件。");
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "邮件发送失败，请稍后重试", exception);
        }
        LocalDateTime sentAt = LocalDateTime.now(TIME_ZONE);
        codes.save(email, encoder.encode(code), sentAt, sentAt.plusMinutes(VALID_MINUTES));
        return COOLDOWN_SECONDS;
    }

    public void verify(String email, String code) {
        var saved = codes.lock(email).orElse(null);
        if (saved == null
                || saved.hash() == null
                || saved.expiresAt() == null
                || !LocalDateTime.now(TIME_ZONE).isBefore(saved.expiresAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "验证码无效或已过期，请重新获取");
        }
        if (saved.failedAttempts() >= MAX_ATTEMPTS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "验证码错误次数过多，请重新获取");
        }
        if (!encoder.matches(code, saved.hash())) {
            codes.recordFailure(email);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "验证码不正确");
        }
    }

    public void consume(String email) {
        codes.consume(email);
    }
}
