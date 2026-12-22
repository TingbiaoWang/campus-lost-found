package com.campus.lostfound.config;

import com.campus.lostfound.user.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    HttpSessionSecurityContextRepository securityRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            UserRepository users,
            HttpSessionSecurityContextRepository repository)
            throws Exception {
        http.securityContext(
                        context ->
                                context.securityContextRepository(repository)
                                        .requireExplicitSave(true))
                .authorizeHttpRequests(
                        auth ->
                                auth.requestMatchers(
                                                "/api/auth/csrf",
                                                "/api/auth/login",
                                                "/api/auth/register",
                                                "/api/auth/register-code",
                                                "/api/health",
                                                "/error")
                                        .permitAll()
                                        .requestMatchers("/api/admin/**")
                                        .hasRole("ADMIN")
                                        .requestMatchers(HttpMethod.OPTIONS, "/**")
                                        .permitAll()
                                        .anyRequest()
                                        .authenticated())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(
                        logout ->
                                logout.logoutUrl("/api/auth/logout")
                                        .logoutSuccessHandler(
                                                (req, res, auth) -> res.setStatus(204)))
                .exceptionHandling(
                        errors ->
                                errors.authenticationEntryPoint(
                                                (req, res, ex) -> writeError(res, 401, "请先登录"))
                                        .accessDeniedHandler(
                                                (req, res, ex) ->
                                                        writeError(res, 403, "无权执行此操作或会话已过期")))
                .addFilterAfter(
                        new OncePerRequestFilter() {
                            @Override
                            protected void doFilterInternal(
                                    HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
                                    throws ServletException, IOException {
                                var auth = SecurityContextHolder.getContext().getAuthentication();
                                if (auth != null && auth.getPrincipal() instanceof Long id) {
                                    var account = users.findById(id).filter(a -> a.enabled());
                                    if (account.isEmpty()) {
                                        SecurityContextHolder.clearContext();
                                        if (request.getSession(false) != null)
                                            request.getSession(false).invalidate();
                                    } else {
                                        var refreshed =
                                                UsernamePasswordAuthenticationToken.authenticated(
                                                        id,
                                                        null,
                                                        List.of(
                                                                new SimpleGrantedAuthority(
                                                                        "ROLE_"
                                                                                + account.get()
                                                                                        .role())));
                                        SecurityContextHolder.getContext()
                                                .setAuthentication(refreshed);
                                    }
                                }
                                chain.doFilter(request, response);
                            }
                        },
                        SecurityContextHolderFilter.class);
        return http.build();
    }

    private static void writeError(HttpServletResponse res, int status, String message)
            throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
