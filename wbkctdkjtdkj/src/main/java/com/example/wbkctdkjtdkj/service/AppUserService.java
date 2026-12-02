package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.entity.AppUser;
import com.example.wbkctdkjtdkj.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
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

    /** 注册：用户名唯一，密码至少 6 位，role 只接受 FARMER，其余按普通用户处理 */
    @Transactional
    public AppUser register(String username, String rawPassword, String role) {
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
        user.setRole("FARMER".equalsIgnoreCase(role) ? "FARMER" : "USER");
        // 农户必须由最高管理员审核通过后才能登录，普通用户注册即生效
        user.setStatus(user.isFarmer() ? "PENDING" : "APPROVED");
        user.setCreatedAt(LocalDateTime.now());
        return appUserRepository.save(user);
    }

    /** 按用户名查询账号 */
    public Optional<AppUser> findByUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return Optional.empty();
        }
        return appUserRepository.findByUsername(username.trim());
    }

    /** 登录：用户名存在且密码匹配 */
    public Optional<AppUser> login(String username, String rawPassword) {
        if (username == null || rawPassword == null) {
            return Optional.empty();
        }
        return appUserRepository.findByUsername(username.trim())
                .filter(user -> passwordEncoder.matches(rawPassword.trim(), user.getPassword()));
    }

    /** 管理端：全部小程序账号，新注册在前 */
    public List<AppUser> findAll() {
        return appUserRepository.findAllByOrderByCreatedAtDesc();
    }

    /** 审核通过农户申请 */
    @Transactional
    public void approve(Long id) {
        require(id).setStatus("APPROVED");
    }

    /** 拒绝农户申请 */
    @Transactional
    public void reject(Long id) {
        require(id).setStatus("REJECTED");
    }

    /** 删除账号（农户离场、账号作废等），不影响已录入的溯源档案 */
    @Transactional
    public void delete(Long id) {
        if (!appUserRepository.existsById(id)) {
            throw new IllegalArgumentException("账号不存在或已被删除");
        }
        appUserRepository.deleteById(id);
    }

    private AppUser require(Long id) {
        return appUserRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("账号不存在或已被删除"));
    }
}
