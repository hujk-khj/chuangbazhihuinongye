package com.example.wbkctdkjtdkj.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 收藏操作表单
 */
public class FavoriteForm {

    @NotNull(message = "缺少用户标识，请先登录")
    private Long userId;

    @NotNull(message = "缺少商品标识")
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
