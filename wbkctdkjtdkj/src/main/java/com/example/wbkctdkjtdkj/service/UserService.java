package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.entity.Role;
import com.example.wbkctdkjtdkj.entity.User;
import com.example.wbkctdkjtdkj.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 用户业务：登录校验、创建用户
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** 登录校验：用户名存在且密码匹配 */
    public Optional<User> login(String username, String rawPassword) {
        if (username == null || rawPassword == null) {
            return Optional.empty();
        }
        return userRepository.findByUsername(username.trim())
                .filter(user -> passwordEncoder.matches(rawPassword, user.getPassword()));
    }

    /** 管理员创建用户 */
    @Transactional
    public User createUser(String username, String rawPassword, String roleName) {
        String name = username == null ? "" : username.trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("用户名不能为空");
        }
        if (name.length() > 50) {
            throw new IllegalArgumentException("用户名不能超过 50 个字符");
        }
        if (rawPassword == null || rawPassword.trim().length() < 6) {
            throw new IllegalArgumentException("密码至少需要 6 位");
        }
        if (userRepository.existsByUsername(name)) {
            throw new IllegalArgumentException("用户名已存在：" + name);
        }

        Role role;
        try {
            role = Role.valueOf(roleName == null ? "FARMER" : roleName.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("角色不正确，请选择系统提供的角色");
        }

        User user = new User();
        user.setUsername(name);
        user.setPassword(passwordEncoder.encode(rawPassword.trim()));
        user.setRole(role);
        user.setCreatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    public List<User> findAll() {
        return userRepository.findAllByOrderByIdAsc();
    }

    /** 删除后台账号：不能删除自己，且必须保留至少一个最高管理员 */
    @Transactional
    public void deleteUser(Long id, Long currentUserId) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("账号不存在或已被删除"));
        if (currentUserId != null && currentUserId.equals(user.getId())) {
            throw new IllegalArgumentException("不能删除当前登录账号");
        }
        if (user.isSuperAdmin() && userRepository.countByRole(Role.SUPER_ADMIN) <= 1) {
            throw new IllegalArgumentException("至少需要保留一个最高管理员账号");
        }
        userRepository.delete(user);
    }

    public long count() {
        return userRepository.count();
    }
}
