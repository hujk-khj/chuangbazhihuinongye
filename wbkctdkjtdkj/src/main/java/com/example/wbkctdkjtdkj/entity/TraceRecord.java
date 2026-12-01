package com.example.wbkctdkjtdkj.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 产品溯源记录
 * traceKey 为系统内部记录标识；对外溯源码 code 由销售端在田间信息完备后生成
 */
@Entity
@Table(name = "trace_record", uniqueConstraints = @UniqueConstraint(columnNames = "trace_key"))
public class TraceRecord {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 内部记录标识，创建溯源时生成，形如 REC-XXXXXXXXXXXX，不作为对外的溯源码 */
    @Column(name = "trace_key", nullable = false, length = 64)
    private String traceKey;

    /** 对外溯源码，由销售端生成，形如 WBKC-XXXXXXXXXXXX */
    @Column(name = "code", length = 64, unique = true)
    private String code;

    @Column(name = "code_generated_at")
    private LocalDateTime codeGeneratedAt;

    @Column(name = "code_generated_by", length = 50)
    private String codeGeneratedBy;

    /** 产品名称 */
    @Column(nullable = false, length = 100)
    private String productName;

    /** 种植 */
    @Column(length = 500)
    private String planting;

    /** 施肥管护 */
    @Column(length = 500)
    private String fertilizing;

    /** 管护（除草、疏果、防虫等日常管理） */
    @Column(length = 500)
    private String care;

    /** 采摘 */
    @Column(length = 500)
    private String harvesting;

    /** 包装 */
    @Column(length = 500)
    private String packaging;

    /** 物流销售（田仓发货） */
    @Column(length = 500)
    private String sales;

    /** 质检报告 */
    @Column(name = "quality_report", length = 500)
    private String qualityReport;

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

    /** 审核状态：各环节提交后置为待审核 */
    @Enumerated(EnumType.STRING)
    @Column(name = "audit_status", length = 20)
    private AuditStatus auditStatus;

    /** 审核意见 */
    @Column(name = "audit_remark", length = 200)
    private String auditRemark;

    /** 审核人 */
    @Column(name = "audited_by", length = 50)
    private String auditedBy;

    @Column(name = "audited_at")
    private LocalDateTime auditedAt;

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

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    /**
     * 是否已生成对外溯源码
     * 兼容历史数据：早期记录的 traceKey 本身就是 WBKC 溯源码
     */
    public boolean isCodeGenerated() {
        if (code != null && !code.isBlank()) {
            return true;
        }
        return traceKey != null && traceKey.startsWith("WBKC-");
    }

    /** 页面展示用的溯源码，未生成时返回 null */
    public String getCodeValue() {
        if (code != null && !code.isBlank()) {
            return code;
        }
        return isCodeGenerated() ? traceKey : null;
    }

    /** 田间基础信息是否已填写（种植、施肥、采摘），用于判断能否生成溯源码 */
    public boolean isFieldComplete() {
        return hasText(planting) && hasText(fertilizing) && hasText(harvesting);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public LocalDateTime getCodeGeneratedAt() {
        return codeGeneratedAt;
    }

    public void setCodeGeneratedAt(LocalDateTime codeGeneratedAt) {
        this.codeGeneratedAt = codeGeneratedAt;
    }

    /** 页面展示用的溯源码生成时间 */
    public String getCodeGeneratedAtText() {
        return codeGeneratedAt == null ? "" : codeGeneratedAt.format(DATE_TIME_FORMATTER);
    }

    public String getCodeGeneratedBy() {
        return codeGeneratedBy;
    }

    public void setCodeGeneratedBy(String codeGeneratedBy) {
        this.codeGeneratedBy = codeGeneratedBy;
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

    public String getCare() {
        return care;
    }

    public void setCare(String care) {
        this.care = care;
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

    public String getQualityReport() {
        return qualityReport;
    }

    public void setQualityReport(String qualityReport) {
        this.qualityReport = qualityReport;
    }

    /** 历史数据没有审核状态时视为已通过 */
    public AuditStatus getAuditStatus() {
        return auditStatus == null ? AuditStatus.APPROVED : auditStatus;
    }

    public void setAuditStatus(AuditStatus auditStatus) {
        this.auditStatus = auditStatus;
    }

    /** 页面展示的审核状态文字 */
    public String getAuditStatusText() {
        return getAuditStatus().getDisplayName();
    }

    /** 页面展示的审核状态样式类 */
    public String getAuditStatusClass() {
        return switch (getAuditStatus()) {
            case PENDING -> "pending";
            case APPROVED -> "approved";
            case REJECTED -> "rejected";
        };
    }

    public String getAuditRemark() {
        return auditRemark;
    }

    public void setAuditRemark(String auditRemark) {
        this.auditRemark = auditRemark;
    }

    public String getAuditedBy() {
        return auditedBy;
    }

    public void setAuditedBy(String auditedBy) {
        this.auditedBy = auditedBy;
    }

    public LocalDateTime getAuditedAt() {
        return auditedAt;
    }

    public void setAuditedAt(LocalDateTime auditedAt) {
        this.auditedAt = auditedAt;
    }

    /** 页面展示用的审核时间 */
    public String getAuditedAtText() {
        return auditedAt == null ? "" : auditedAt.format(DATE_TIME_FORMATTER);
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
