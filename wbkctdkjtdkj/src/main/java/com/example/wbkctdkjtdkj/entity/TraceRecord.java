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
 * 产品溯源记录
 * 每条记录自动生成唯一溯源码 traceKey，并以此生成二维码
 */
@Entity
@Table(name = "trace_record", uniqueConstraints = @UniqueConstraint(columnNames = "trace_key"))
public class TraceRecord {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 唯一溯源码，形如 WBKC-XXXXXXXXXXXX */
    @Column(name = "trace_key", nullable = false, length = 64)
    private String traceKey;

    /** 产品名称 */
    @Column(nullable = false, length = 100)
    private String productName;

    /** 种植 */
    @Column(length = 500)
    private String planting;

    /** 施肥管护 */
    @Column(length = 500)
    private String fertilizing;

    /** 采摘分拣 */
    @Column(length = 500)
    private String harvesting;

    /** 包装 */
    @Column(length = 500)
    private String packaging;

    /** 物流销售 */
    @Column(length = 500)
    private String sales;

    /** 各环节现场图片文件名（存放于 image 目录） */
    @Column(name = "planting_image", length = 150)
    private String plantingImage;

    @Column(name = "fertilizing_image", length = 150)
    private String fertilizingImage;

    @Column(name = "harvesting_image", length = 150)
    private String harvestingImage;

    @Column(name = "packaging_image", length = 150)
    private String packagingImage;

    @Column(name = "sales_image", length = 150)
    private String salesImage;

    /** 录入人用户名 */
    @Column(length = 50)
    private String createdBy;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    /** 页面展示用的创建时间 */
    public String getCreatedAtText() {
        return createdAt == null ? "" : createdAt.format(DATE_TIME_FORMATTER);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTraceKey() {
        return traceKey;
    }

    public void setTraceKey(String traceKey) {
        this.traceKey = traceKey;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getPlanting() {
        return planting;
    }

    public void setPlanting(String planting) {
        this.planting = planting;
    }

    public String getFertilizing() {
        return fertilizing;
    }

    public void setFertilizing(String fertilizing) {
        this.fertilizing = fertilizing;
    }

    public String getHarvesting() {
        return harvesting;
    }

    public void setHarvesting(String harvesting) {
        this.harvesting = harvesting;
    }

    public String getPackaging() {
        return packaging;
    }

    public void setPackaging(String packaging) {
        this.packaging = packaging;
    }

    public String getSales() {
        return sales;
    }

    public void setSales(String sales) {
        this.sales = sales;
    }

    public String getPlantingImage() {
        return plantingImage;
    }

    public void setPlantingImage(String plantingImage) {
        this.plantingImage = plantingImage;
    }

    public String getFertilizingImage() {
        return fertilizingImage;
    }

    public void setFertilizingImage(String fertilizingImage) {
        this.fertilizingImage = fertilizingImage;
    }

    public String getHarvestingImage() {
        return harvestingImage;
    }

    public void setHarvestingImage(String harvestingImage) {
        this.harvestingImage = harvestingImage;
    }

    public String getPackagingImage() {
        return packagingImage;
    }

    public void setPackagingImage(String packagingImage) {
        this.packagingImage = packagingImage;
    }

    public String getSalesImage() {
        return salesImage;
    }

    public void setSalesImage(String salesImage) {
        this.salesImage = salesImage;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
