package com.ai.resume.controller;

import com.ai.resume.common.Result;
import com.ai.resume.dto.LoginRequest;
import com.ai.resume.dto.PasswordRequest;
import com.ai.resume.dto.RegisterRequest;
import com.ai.resume.dto.UpdateUserRequest;
import com.ai.resume.entity.User;
import com.ai.resume.security.UserContext;
import com.ai.resume.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/register")
    public Result<User> register(@Valid @RequestBody RegisterRequest req) {
        return Result.ok(userService.register(req));
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginRequest req, HttpServletRequest request) {
        return Result.ok(userService.login(req, getClientIp(request)));
    }

    @PostMapping("/token/refresh")
    public Result<Map<String, Object>> refresh(@RequestBody(required = false) Map<String, String> body) {
        String refreshToken = body == null ? null : body.get("refreshToken");
        return Result.ok(userService.refresh(refreshToken));
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request, @RequestBody(required = false) Map<String, String> body) {
        String refreshToken = body == null ? null : body.get("refreshToken");
        userService.logout(resolveToken(request), refreshToken);
        return Result.ok();
    }

    @GetMapping("/info")
    public Result<User> info() {
        return Result.ok(userService.info(UserContext.getUserId()));
    }

    @PutMapping("/info")
    public Result<User> updateInfo(@RequestBody UpdateUserRequest req) {
        return Result.ok(userService.updateInfo(UserContext.getUserId(), req));
    }

    @PutMapping("/password")
    public Result<Void> updatePassword(@Valid @RequestBody PasswordRequest req) {
        userService.updatePassword(UserContext.getUserId(), req);
        return Result.ok();
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) {
            ip = request.getRemoteAddr();
        } else {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
