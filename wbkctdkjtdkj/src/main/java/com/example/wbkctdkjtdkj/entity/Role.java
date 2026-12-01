package com.example.wbkctdkjtdkj.entity;

/**
 * 后台用户角色：按农业产业链简化为三种分工
 * SUPER_ADMIN —— 最高管理员，可进行全部操作，并审核记录、管理账号
 * FARMER      —— 农户，负责种植、施肥、管护、采摘田间环节
 * OPERATOR    —— 经营商（销售端），负责生成溯源码、商品上架、销售数据分析，以及包装、质检报告、田仓发货
 */
public enum Role {

    SUPER_ADMIN("最高管理员"),
    FARMER("农户"),
    OPERATOR("经营商");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** CSS 类名后缀，例如 super-admin */
    public String getCssName() {
        return name().toLowerCase().replace('_', '-');
    }

    /** 是否最高管理员 */
    public boolean isSuperAdmin() {
        return this == SUPER_ADMIN;
    }

    /** 是否具备审核权限，审核由最高管理员完成 */
    public boolean isAuditor() {
        return this == SUPER_ADMIN;
    }

    /** 用户管理仅最高管理员可用 */
    public boolean canManageUsers() {
        return this == SUPER_ADMIN;
    }

    /** 新建溯源档案：农户录入，最高管理员也可 */
    public boolean canCreateTrace() {
        return this == SUPER_ADMIN || this == FARMER;
    }

    /** 生成对外溯源码：由销售端负责，最高管理员也可 */
    public boolean canGenerateCode() {
        return this == SUPER_ADMIN || this == OPERATOR;
    }

    /** 田间环节：种植、施肥、管护、采摘 */
    public boolean canEditField() {
        return this == SUPER_ADMIN || this == FARMER;
    }

    /** 经营环节：包装、质检报告、田仓发货 */
    public boolean canEditOperations() {
        return this == SUPER_ADMIN || this == OPERATOR;
    }

    /** 审核：最高管理员 */
    public boolean canAudit() {
        return this == SUPER_ADMIN;
    }

    /** 商品管理：销售端负责上架商品，最高管理员也可 */
    public boolean canManageProducts() {
        return this == SUPER_ADMIN || this == OPERATOR;
    }

    /** 数据分析：销售端查看用户购买倾向，最高管理员也可 */
    public boolean canViewAnalytics() {
        return this == SUPER_ADMIN || this == OPERATOR;
    }
}
