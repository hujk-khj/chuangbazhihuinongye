package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.entity.AppUser;
import com.example.wbkctdkjtdkj.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 小程序用户业务：注册与登录
 */
@Service
public class AppUserService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    public AppUserService(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** 注册：用户名唯一，密码至少 6 位 */
    @Transactional
    public AppUser register(String username, String rawPassword) {
        String name = username == null ? "" : username.trim();
        String password = rawPassword == null ? "" : rawPassword.trim();
        if (name.length() < 2 || name.length() > 20) {
            throw new IllegalArgumentException("用户名需为 2-20 个字符");
        }
        if (password.length() < 6 || password.length() > 32) {
            throw new IllegalArgumentException("密码需为 6-32 位");
        }
        if (appUserRepository.existsByUsername(name)) {
            throw new IllegalArgumentException("用户名已存在，请直接登录");
        }

        AppUser user = new AppUser();
        user.setUsername(name);
        user.setPassword(passwordEncoder.encode(password));
        user.setCreatedAt(LocalDateTime.now());
        return appUserRepository.save(user);
    }

    /** 登录：用户名存在且密码匹配 */
    public Optional<AppUser> login(String username, String rawPassword) {
        if (username == null || rawPassword == null) {
            return Optional.empty();
        }
        return appUserRepository.findByUsername(username.trim())
                .filter(user -> passwordEncoder.matches(rawPassword.trim(), user.getPassword()));
    }
}
