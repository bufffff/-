package com.learning.controller;

import com.learning.dto.*;
import com.learning.service.AuthService;
import com.learning.util.JwtUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 认证接口 - 网关转发 /api/auth/** 到本服务 /auth/**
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
        @RequestBody ProfileUpdateRequest request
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
            return ResponseEntity.status(401).body(Map.of("message", "token 无效或已过期"));
        }
    }

    /**
     * 获取联系人列表（用于一对一即时通讯）
     */
    @GetMapping("/contacts")
    public ResponseEntity<?> contacts(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("message", "未登录或 token 无效"));
        }
        String token = authHeader.substring(7);
        try {
            String username = jwtUtil.getUsernameFromToken(token);
            java.util.List<UserDto> list = authService.listContacts(username);
            return ResponseEntity.ok(list);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("message", "token 无效或已过期"));
        }
    }

    /**
     * 管理员：获取全量用户列表
     */
    @GetMapping("/admin/users")
    public ResponseEntity<?> listAllUsers(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (!isAdmin(authHeader)) {
            return ResponseEntity.status(403).body(Map.of("message", "无权限访问"));
        }
        return ResponseEntity.ok(authService.listAllUsers());
    }

    /**
     * 管理员：创建用户
     */
    @PostMapping("/admin/users")
    public ResponseEntity<?> createUser(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @Valid @RequestBody AdminUserCreateRequest request
    ) {
        if (!isAdmin(authHeader)) {
            return ResponseEntity.status(403).body(Map.of("message", "无权限访问"));
        }
        try {
            return ResponseEntity.ok(authService.adminCreateUser(request));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /**
     * 管理员：更新用户角色/状态等
     */
    @PutMapping("/admin/users/{id}")
    public ResponseEntity<?> updateUser(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @PathVariable Long id,
        @Valid @RequestBody AdminUserUpdateRequest request
    ) {
        if (!isAdmin(authHeader)) {
            return ResponseEntity.status(403).body(Map.of("message", "无权限访问"));
        }
        try {
            return ResponseEntity.ok(authService.adminUpdateUser(id, request));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /**
     * 管理员：重置用户密码（默认重置为 123456）
     */
    @PostMapping("/admin/users/{id}/reset-password")
    public ResponseEntity<?> resetPassword(
        @RequestHeader(value = "Authorization", required = false) String authHeader,
        @PathVariable Long id
    ) {
        if (!isAdmin(authHeader)) {
            return ResponseEntity.status(403).body(Map.of("message", "无权限访问"));
        }
        try {
            authService.adminResetPassword(id, "123456");
            return ResponseEntity.ok(Map.of("success", true, "message", "密码已重置为 123456"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    private boolean isAdmin(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return false;
        }
        String token = authHeader.substring(7);
        try {
            String role = jwtUtil.getRoleFromToken(token);
            return "admin".equalsIgnoreCase(role);
        } catch (Exception e) {
            return false;
        }
    }
}
