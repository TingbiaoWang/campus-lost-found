package com.campus.lostfound.user.controller;

import com.campus.lostfound.user.dto.EmailCodeRequest;
import com.campus.lostfound.user.dto.LoginRequest;
import com.campus.lostfound.user.dto.RegisterRequest;
import com.campus.lostfound.user.dto.UserView;
import com.campus.lostfound.user.model.UserAccount;
import com.campus.lostfound.user.service.RegistrationEmailService;
import com.campus.lostfound.user.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserService users;
    private final RegistrationEmailService registrationEmail;
    private final HttpSessionSecurityContextRepository securityRepository;

    public AuthController(
            UserService users,
            RegistrationEmailService registrationEmail,
            HttpSessionSecurityContextRepository securityRepository) {
        this.users = users;
        this.registrationEmail = registrationEmail;
        this.securityRepository = securityRepository;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
    }

    @PostMapping("/login")
    public UserView login(
            @Valid @RequestBody LoginRequest body,
            HttpServletRequest request,
            HttpServletResponse response) {
        UserAccount account = users.authenticate(body.username(), body.password());
        request.getSession(true);
        request.changeSessionId();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        account.id(),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + account.role()))));
        SecurityContextHolder.setContext(context);
        securityRepository.saveContext(context, request, response);
        return account.view();
    }

    @PostMapping("/register")
    public UserView register(@Valid @RequestBody RegisterRequest body) {
        return users.register(
                        body.username(), body.password(), body.email(), body.verificationCode())
                .view();
    }

    @PostMapping("/register-code")
    public Map<String, Integer> sendRegistrationCode(@Valid @RequestBody EmailCodeRequest body) {
        return Map.of("retryAfterSeconds", registrationEmail.sendCode(body.email()));
    }

    @GetMapping("/me")
    public UserView me(Authentication authentication) {
        return users.get((Long) authentication.getPrincipal()).view();
    }
}
