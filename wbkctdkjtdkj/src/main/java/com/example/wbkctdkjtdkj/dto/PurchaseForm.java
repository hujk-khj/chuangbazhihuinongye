package com.example.wbkctdkjtdkj.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 购买下单表单
 */
public class PurchaseForm {

    @NotNull(message = "缺少用户标识，请先登录")
    private Long userId;

    @NotNull(message = "缺少商品标识")
    private Long productId;

    /** 购买数量，缺省为 1 */
    private Integer quantity;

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

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
