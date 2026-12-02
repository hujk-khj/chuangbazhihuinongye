package com.example.wbkctdkjtdkj.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

/**
 * 小程序用户（消费者账号）
 * 与后台管理员账号（sys_user）相互独立，每个消费者有自己的账号
 */
@Entity
@Table(name = "app_user", uniqueConstraints = @UniqueConstraint(columnNames = "username"))
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 登录用户名，唯一 */
    @Column(nullable = false, length = 50)
    private String username;

    /** BCrypt 加密后的密码 */
    @Column(nullable = false, length = 100)
    private String password;

    /** 小程序角色：USER 普通用户 / FARMER 农户，历史数据为空时按普通用户处理 */
    @Column(length = 10)
    private String role;

    /**
     * 审核状态：PENDING 待审核 / APPROVED 已通过 / REJECTED 已拒绝。
     * 普通用户自动通过；历史农户数据为空时按已通过处理，避免影响已有账号。
     */
    @Column(length = 12)
    private String status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    /** 是否农户账号 */
    public boolean isFarmer() {
        return "FARMER".equalsIgnoreCase(role);
    }

    /** 是否待审核 */
    public boolean isPending() {
        return isFarmer() && "PENDING".equalsIgnoreCase(status);
    }

    /** 是否已被拒绝 */
    public boolean isRejected() {
        return isFarmer() && "REJECTED".equalsIgnoreCase(status);
    }

    /** 是否允许登录：普通用户直接通过；农户需审核通过 */
    public boolean isApproved() {
        if (!isFarmer()) {
            return true;
        }
        return status == null || status.isBlank() || "APPROVED".equalsIgnoreCase(status);
    }

    public String getStatusText() {
        if (!isFarmer()) {
            return "正常";
        }
        if (isPending()) {
            return "待审核";
        }
        if (isRejected()) {
            return "已拒绝";
        }
        return "已通过";
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
