package com.yantuji.module.user.controller;

import com.yantuji.common.R;
import com.yantuji.module.user.dto.UserDtos;
import com.yantuji.module.user.service.UserService;
import com.yantuji.security.UserContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/auth/register")
    public R<UserDtos.LoginResponse> register(@Valid @RequestBody UserDtos.RegisterRequest request) {
        return R.ok(userService.register(request));
    }

    @PostMapping("/auth/login")
    public R<UserDtos.LoginResponse> login(@Valid @RequestBody UserDtos.LoginRequest request) {
        return R.ok(userService.login(request));
    }

    @GetMapping("/user/profile")
    public R<UserDtos.UserVO> profile() {
        return R.ok(userService.profile(UserContext.require()));
    }

    @PutMapping("/user/profile")
    public R<UserDtos.UserVO> updateProfile(@Valid @RequestBody UserDtos.ProfileRequest request) {
        return R.ok(userService.updateProfile(UserContext.require(), request));
    }

    @PutMapping("/user/password")
    public R<Void> changePassword(@Valid @RequestBody UserDtos.PasswordRequest request) {
        userService.changePassword(UserContext.require(), request);
        return R.ok();
    }

    @GetMapping("/user/subjects")
    public R<List<UserDtos.SubjectVO>> subjects() {
        return R.ok(userService.subjects(UserContext.require()));
    }

    @PostMapping("/user/subjects")
    public R<UserDtos.SubjectVO> addSubject(@Valid @RequestBody UserDtos.SubjectRequest request) {
        return R.ok(userService.addSubject(UserContext.require(), request));
    }

    @DeleteMapping("/user/subjects/{id}")
    public R<Void> deleteSubject(@PathVariable Long id) {
        userService.deleteSubject(UserContext.require(), id);
        return R.ok();
    }
}
