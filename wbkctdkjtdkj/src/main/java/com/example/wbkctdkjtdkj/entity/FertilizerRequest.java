package com.example.wbkctdkjtdkj.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * 果树缺肥求助
 * 农户在田间巡园时判断果树缺什么肥，发起求助；用户端收到提醒后购买对应肥料
 */
@Entity
@Table(name = "fertilizer_request", indexes = {
        @Index(name = "idx_fert_tree", columnList = "treeKey"),
        @Index(name = "idx_fert_status", columnList = "status")
})
public class FertilizerRequest {

    /** 待用户购买 */
    public static final String STATUS_PENDING = "PENDING";
    /** 用户已购买 */
    public static final String STATUS_PURCHASED = "PURCHASED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属果树编号 */
    @Column(nullable = false, length = 40)
    private String treeKey;

    /** 果树主人 id，对应 app_user.id */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** 果树主人昵称快照 */
    @Column(name = "user_name", nullable = false, length = 50)
    private String userName;

    /** 果树名称快照 */
    @Column(name = "tree_name", nullable = false, length = 30)
    private String treeName;

    /** 上报农户昵称 */
    @Column(name = "farmer_name", nullable = false, length = 50)
    private String farmerName;

    /** 缺肥类型，如「缺钾」 */
    @Column(name = "deficit_type", nullable = false, length = 20)
    private String deficitType;

    /** 建议购买的肥料，如「硫酸钾」 */
    @Column(name = "fertilizer_name", nullable = false, length = 60)
    private String fertilizerName;

    /** 农户补充说明 */
    @Lob
    @Column(columnDefinition = "TEXT")
    private String note;

    /** 状态：PENDING 待购买 / PURCHASED 已购买 */
    @Column(nullable = false, length = 20)
    private String status;

    /** 上报时间 */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /** 用户购买时间 */
    @Column(name = "purchased_at")
    private LocalDateTime purchasedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTreeKey() {
        return treeKey;
    }

    public void setTreeKey(String treeKey) {
        this.treeKey = treeKey;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getTreeName() {
        return treeName;
    }

    public void setTreeName(String treeName) {
        this.treeName = treeName;
    }

    public String getFarmerName() {
        return farmerName;
    }

    public void setFarmerName(String farmerName) {
        this.farmerName = farmerName;
    }

    public String getDeficitType() {
        return deficitType;
    }

    public void setDeficitType(String deficitType) {
        this.deficitType = deficitType;
    }

    public String getFertilizerName() {
        return fertilizerName;
    }

    public void setFertilizerName(String fertilizerName) {
        this.fertilizerName = fertilizerName;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getPurchasedAt() {
        return purchasedAt;
    }

    public void setPurchasedAt(LocalDateTime purchasedAt) {
        this.purchasedAt = purchasedAt;
    }
}
