package com.example.wbkctdkjtdkj.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 系统用户
 * 默认内置管理员：admin / 123456
 */
@Entity
@Table(name = "sys_user", uniqueConstraints = @UniqueConstraint(columnNames = "username"))
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 登录用户名，唯一 */
    @Column(nullable = false, length = 50)
    private String username;

    /** BCrypt 加密后的密码 */
    @Column(nullable = false, length = 100)
    private String password;

    /** 角色：ADMIN / USER */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    /** 是否最高管理员 */
    public boolean isSuperAdmin() {
        return role == Role.SUPER_ADMIN;
    }

    /** 是否具备审核权限 */
    public boolean isAuditor() {
        return role != null && role.isAuditor();
    }

    /** 页面权限判断：能否管理用户 */
    public boolean isCanManageUsers() {
        return role != null && role.canManageUsers();
    }

    /** 页面权限判断：能否新建溯源档案 */
    public boolean isCanCreateTrace() {
        return role != null && role.canCreateTrace();
    }

    /** 页面权限判断：能否生成对外溯源码 */
    public boolean isCanGenerateCode() {
        return role != null && role.canGenerateCode();
    }

    /** 页面权限判断：能否填写田间环节（种植、施肥、管护、采摘） */
    public boolean isCanEditField() {
        return role != null && role.canEditField();
    }

    /** 页面权限判断：能否填写经营环节（包装、质检、发货） */
    public boolean isCanEditOperations() {
        return role != null && role.canEditOperations();
    }

    /** 页面权限判断：能否审核 */
    public boolean isCanAudit() {
        return role != null && role.canAudit();
    }

    /** 页面权限判断：能否管理商品 */
    public boolean isCanManageProducts() {
        return role != null && role.canManageProducts();
    }

    /** 页面权限判断：能否查看数据分析 */
    public boolean isCanViewAnalytics() {
        return role != null && role.canViewAnalytics();
    }

    /** 导航角色徽标的样式类 */
    public String getBadgeClass() {
        if (role == null) {
            return "role-user";
        }
        return switch (role) {
            case SUPER_ADMIN -> "role-super";
            case FARMER -> "role-farmer";
            case OPERATOR -> "role-operator";
        };
    }

    /** 页面展示用的创建时间 */
    public String getCreatedAtText() {
        return createdAt == null ? "" : createdAt.format(DATE_TIME_FORMATTER);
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

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
