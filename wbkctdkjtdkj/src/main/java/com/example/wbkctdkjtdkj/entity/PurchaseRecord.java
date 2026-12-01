package com.example.wbkctdkjtdkj.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * 商品购买记录
 * 小程序用户点击「立即购买」并确认下单后生成一条记录，用于统计商品购买量
 */
@Entity
@Table(name = "purchase_record")
public class PurchaseRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 购买用户 id */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** 商品 id */
    @Column(name = "product_id", nullable = false)
    private Long productId;

    /** 商品名称快照，避免商品改名后统计失真 */
    @Column(name = "product_name", length = 100)
    private String productName;

    /** 购买数量，当前小程序默认每次下单 1 件 */
    @Column(nullable = false)
    private Integer quantity;

    /** 下单时间 */
    @Column(name = "purchased_at", nullable = false)
    private LocalDateTime purchasedAt;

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

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public LocalDateTime getPurchasedAt() {
        return purchasedAt;
    }

    public void setPurchasedAt(LocalDateTime purchasedAt) {
        this.purchasedAt = purchasedAt;
    }
}
