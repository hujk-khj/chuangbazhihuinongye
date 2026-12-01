package com.example.wbkctdkjtdkj.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * 用户领养的果树
 * 每个小程序用户可领养自己的果树，果树下的每一次照料动作记录在 TreeLog 表
 */
@Entity
@Table(name = "adopted_tree", indexes = {
        @Index(name = "idx_tree_user", columnList = "userId")
})
public class AdoptedTree {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 果树唯一编号，对外展示，如 TREE-20261130-8F2A */
    @Column(nullable = false, unique = true, length = 40)
    private String treeKey;

    /** 领养用户 id，对应 app_user.id */
    @Column(nullable = false)
    private Long userId;

    /** 领养人昵称，冗余保存便于展示 */
    @Column(nullable = false, length = 50)
    private String ownerName;

    /** 果树名字，用户自定义，如“小猕” */
    @Column(nullable = false, length = 30)
    private String name;

    /** 品种，如徐香、翠香 */
    @Column(nullable = false, length = 30)
    private String variety;

    /** 地块编号，如 A-03 区 12 号 */
    @Column(nullable = false, length = 40)
    private String plotNo;

    /** 领养时间 */
    @Column(nullable = false)
    private LocalDateTime adoptDate;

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

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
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

    public String getPlotNo() {
        return plotNo;
    }

    public void setPlotNo(String plotNo) {
        this.plotNo = plotNo;
    }

    public LocalDateTime getAdoptDate() {
        return adoptDate;
    }

    public void setAdoptDate(LocalDateTime adoptDate) {
        this.adoptDate = adoptDate;
    }
}
