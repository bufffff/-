package com.learning.service;

import com.learning.dto.LoginRequest;
import com.learning.dto.LoginResponse;
import com.learning.dto.ProfileUpdateRequest;
import com.learning.dto.RegisterRequest;
import com.learning.dto.UserDto;
import com.learning.entity.User;
import com.learning.repository.UserRepository;
import com.learning.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    /**
     * 登录：校验密码，返回 JWT 与用户信息（与前端约定一致）
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
            .orElseThrow(() -> new RuntimeException("用户名或密码错误"));
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new RuntimeException("账号已被禁用");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }
        String token = jwtUtil.generateToken(user);
        return LoginResponse.of(token, UserDto.fromEntity(user));
    }

    /**
     * 注册：BCrypt 加密密码后入库
     */
    @Transactional
    public void register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("用户名已存在");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("邮箱已被注册");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(request.getEmail());
        user.setRealName(request.getRealName() != null ? request.getRealName() : request.getUsername());
        user.setRole(request.getRole() != null ? User.Role.valueOf(request.getRole()) : User.Role.student);
        user.setStatus(1);
        userRepository.save(user);
    }

    /**
     * 根据用户名获取当前用户（JWT 解析后调用）
     */
    @Transactional(readOnly = true)
    public UserDto getUserByUsername(String username) {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        return UserDto.fromEntity(user);
    }

    /**
     * 更新个人资料：仅允许修改当前登录用户的姓名与头像
     */
    @Transactional
    public UserDto updateProfile(String username, ProfileUpdateRequest request) {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));

        if (request.getName() != null && !request.getName().isBlank()) {
            user.setRealName(request.getName());
        }
        if (request.getAvatar() != null) {
            user.setAvatar(request.getAvatar());
        }

        User saved = userRepository.save(user);
        return UserDto.fromEntity(saved);
    }
}
