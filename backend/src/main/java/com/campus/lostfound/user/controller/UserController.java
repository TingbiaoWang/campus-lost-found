package com.campus.lostfound.user.controller;

import com.campus.lostfound.user.dto.PasswordRequest;
import com.campus.lostfound.user.dto.ProfileRequest;
import com.campus.lostfound.user.dto.UserView;
import com.campus.lostfound.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
public class UserController {
    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @PutMapping
    public UserView update(@Valid @RequestBody ProfileRequest body, Authentication auth) {
        return users.updateProfile((Long) auth.getPrincipal(), body.displayName(), body.email())
                .view();
    }

    @PutMapping("/password")
    public void password(@Valid @RequestBody PasswordRequest body, Authentication auth) {
        users.changePassword((Long) auth.getPrincipal(), body.oldPassword(), body.newPassword());
    }
}
