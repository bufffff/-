package com.learning.controller;

import com.learning.dto.LoginRequest;
import com.learning.dto.LoginResponse;
import com.learning.dto.ProfileUpdateRequest;
import com.learning.dto.RegisterRequest;
import com.learning.dto.UserDto;
import com.learning.service.AuthService;
import com.learning.util.JwtUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 认证接口 - 与前端约定：/api/auth/login, /api/auth/register, /api/auth/user
 * 对接 Vue3 前端，返回 RESTful 格式
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        try {
            LoginResponse response = authService.login(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.status(401).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        try {
            authService.register(request);
            return ResponseEntity.ok(Map.of("success", true, "message", "注册成功，请登录"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    /**
     * 获取当前用户信息 - 请求头 Authorization: Bearer <token>
     */
    @GetMapping("/user")
    public ResponseEntity<?> getUser(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("message", "未登录或 token 无效"));
        }
        String token = authHeader.substring(7);
        try {
            String username = jwtUtil.getUsernameFromToken(token);
            UserDto user = authService.getUserByUsername(username);
            return ResponseEntity.ok(user);
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("message", "token 无效或已过期"));
        }
    }

    /**
     * 更新个人资料：姓名与头像
     */
    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @Valid @RequestBody ProfileUpdateRequest request
    ) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("message", "未登录或 token 无效"));
        }
        String token = authHeader.substring(7);
        try {
            String username = jwtUtil.getUsernameFromToken(token);
            UserDto user = authService.updateProfile(username, request);
            return ResponseEntity.ok(user);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("message", "更新失败"));
        }
    }
}
