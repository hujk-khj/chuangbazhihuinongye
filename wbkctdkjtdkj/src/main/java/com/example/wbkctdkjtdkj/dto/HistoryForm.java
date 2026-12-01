package com.example.wbkctdkjtdkj.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 浏览记录提交表单
 */
public class HistoryForm {

    @NotNull(message = "缺少用户标识，请先登录")
    private Long userId;

    /** 商品 id */
    private Long productId;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }
}
