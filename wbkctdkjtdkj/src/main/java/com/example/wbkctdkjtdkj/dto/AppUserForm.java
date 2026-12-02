package com.example.wbkctdkjtdkj.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 小程序账号登录 / 注册表单
 */
public class AppUserForm {

    @NotBlank(message = "请输入用户名")
    @Size(min = 2, max = 20, message = "用户名需为 2-20 个字符")
    private String username;

    @NotBlank(message = "请输入密码")
    @Size(min = 6, max = 32, message = "密码需为 6-32 位")
    private String password;

    /** 注册角色：USER 普通用户 / FARMER 农户，登录时忽略 */
    private String role;

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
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
}
