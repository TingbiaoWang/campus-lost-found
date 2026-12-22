package com.campus.lostfound.user.controller;

import com.campus.lostfound.user.dto.UserRequest;
import com.campus.lostfound.user.dto.UserView;
import com.campus.lostfound.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {
    private final UserService users;

    public AdminUserController(UserService users) {
        this.users = users;
    }

    @GetMapping
    public UserService.Page list(
            @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        if (page < 1 || size < 1 || size > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "分页参数无效");
        return users.search(query, page, size);
    }

    @PostMapping
    public UserView create(@Valid @RequestBody UserRequest body) {
        return users.create(
                        body.username(),
                        body.password(),
                        body.displayName(),
                        body.email(),
                        body.role(),
                        body.enabled())
                .view();
    }

    @PutMapping("/{id}")
    public UserView update(
            @PathVariable long id, @Valid @RequestBody UserRequest body, Authentication auth) {
        return users.update(
                        id,
                        (Long) auth.getPrincipal(),
                        body.username(),
                        body.displayName(),
                        body.email(),
                        body.role(),
                        body.enabled(),
                        body.password())
                .view();
    }
}
