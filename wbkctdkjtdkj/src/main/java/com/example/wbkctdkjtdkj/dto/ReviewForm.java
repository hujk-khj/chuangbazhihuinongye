package com.example.wbkctdkjtdkj.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 商品评价表单
 */
public class ReviewForm {

    @NotNull(message = "缺少用户标识，请先登录")
    private Long userId;

    @NotNull(message = "缺少商品标识")
    private Long productId;

    @NotNull(message = "请选择星级")
    @Min(value = 1, message = "星级最低为 1 星")
    @Max(value = 5, message = "星级最高为 5 星")
    private Integer rating;

    /** 评价内容，可为空，最多 200 字 */
    private String content;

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

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
