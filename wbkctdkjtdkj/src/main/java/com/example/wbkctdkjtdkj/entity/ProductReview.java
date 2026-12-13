package com.example.wbkctdkjtdkj.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 商品评价
 * 只有购买过该商品的用户才能提交，每个用户对同一商品保留一条评价（可修改）
 */
@Entity
@Table(name = "product_review", uniqueConstraints = @UniqueConstraint(
        name = "uk_review_user_product", columnNames = {"user_id", "product_id"}))
public class ProductReview {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 评价用户 id */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** 商品 id */
    @Column(name = "product_id", nullable = false)
    private Long productId;

    /** 评价时用户名快照，避免账号改名后历史评价显示不一致 */
    @Column(name = "user_name", nullable = false, length = 50)
    private String userName;

    /** 星级 1-5 */
    @Column(nullable = false)
    private Integer rating;

    /** 评价内容，可为空 */
    @Column(length = 500)
    private String content;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public String getCreatedAtText() {
        return createdAt == null ? "" : createdAt.format(DATE_FORMAT);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
