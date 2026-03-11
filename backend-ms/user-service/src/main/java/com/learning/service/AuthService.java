package com.learning.service;

import com.learning.dto.*;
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

    @Transactional
    public void register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("用户名已存在");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName() != null ? request.getRealName() : request.getUsername());
        user.setRole(request.getRole() != null ? User.Role.valueOf(request.getRole()) : User.Role.student);
        user.setStatus(1);
        userRepository.save(user);
    }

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

    /**
     * 获取当前用户可见的联系人列表（用于一对一即时通讯）
     */
    @Transactional(readOnly = true)
    public java.util.List<UserDto> listContacts(String username) {
        User me = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        return userRepository.findAll().stream()
            .filter(u -> !u.getId().equals(me.getId()))
            .map(UserDto::fromEntity)
            .toList();
    }

    /**
     * 管理员：获取全量用户列表
     */
    @Transactional(readOnly = true)
    public java.util.List<UserDto> listAllUsers() {
        return userRepository.findAll().stream()
            .map(UserDto::fromEntity)
            .toList();
    }

    /**
     * 管理员：创建新用户（带初始密码）
     */
    @Transactional
    public UserDto adminCreateUser(AdminUserCreateRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("用户名已存在");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName() != null ? request.getRealName() : request.getUsername());
        user.setRole(request.getRole() != null ? User.Role.valueOf(request.getRole()) : User.Role.student);
        user.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        User saved = userRepository.save(user);
        return UserDto.fromEntity(saved);
    }

    /**
     * 管理员：更新用户角色、邮箱与状态
     */
    @Transactional
    public UserDto adminUpdateUser(Long userId, AdminUserUpdateRequest request) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        if (request.getRealName() != null) {
          user.setRealName(request.getRealName());
        }
        if (request.getRole() != null) {
            user.setRole(User.Role.valueOf(request.getRole()));
        }
        if (request.getStatus() != null) {
            user.setStatus(request.getStatus());
        }
        User saved = userRepository.save(user);
        return UserDto.fromEntity(saved);
    }

    /**
     * 管理员：重置用户密码
     */
    @Transactional
    public void adminResetPassword(Long userId, String newPassword) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }
}
