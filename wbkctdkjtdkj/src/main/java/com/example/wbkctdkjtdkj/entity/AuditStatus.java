package com.example.wbkctdkjtdkj.entity;

/**
 * 溯源档案审核状态
 * 各角色提交环节记录后进入待审核，由审核管理员或最高管理员处理
 */
public enum AuditStatus {

    PENDING("待审核"),
    APPROVED("已通过"),
    REJECTED("已驳回");

    private final String displayName;

    AuditStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
