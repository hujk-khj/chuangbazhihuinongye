package com.example.wbkctdkjtdkj.entity;

/**
 * 用户角色：系统默认两个等级
 * ADMIN —— 管理员，可管理用户与溯源信息
 * USER  —— 普通用户，可录入溯源信息
 */
public enum Role {

    ADMIN("管理员"),
    USER("普通用户");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
