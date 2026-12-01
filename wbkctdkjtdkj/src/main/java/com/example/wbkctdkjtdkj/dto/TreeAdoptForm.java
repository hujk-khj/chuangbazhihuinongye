package com.example.wbkctdkjtdkj.dto;

/**
 * 领养果树提交表单
 */
public class TreeAdoptForm {

    /** 当前登录的小程序用户 id */
    private Long userId;

    /** 用户昵称 */
    private String username;

    /** 给果树起的名字 */
    private String name;

    /** 品种 */
    private String variety;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getVariety() {
        return variety;
    }

    public void setVariety(String variety) {
        this.variety = variety;
    }
}
