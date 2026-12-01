package com.example.wbkctdkjtdkj.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;

/**
 * 商品录入表单
 * 字段：名称、售价、单位、简介、封面图、关联溯源码
 */
public class ProductForm {

    @NotBlank(message = "请输入商品名称")
    @Size(max = 100, message = "商品名称不能超过 100 个字符")
    private String name;

    @NotNull(message = "请输入商品售价")
    @DecimalMin(value = "0.01", message = "售价必须大于 0")
    private BigDecimal price;

    @Size(max = 20, message = "单位不能超过 20 个字符")
    private String unit;

    @Size(max = 500, message = "商品简介不能超过 500 个字符")
    private String summary;

    /** 关联溯源码（选填） */
    @Size(max = 64, message = "溯源码长度不正确")
    private String traceKey;

    /** 封面图在线链接（选填），填写后优先于上传文件 */
    @Size(max = 500, message = "封面图链接不能超过 500 个字符")
    @Pattern(regexp = "(?i)^(https?://.*)?$", message = "封面图链接需以 http:// 或 https:// 开头")
    private String coverUrl;

    /** 封面图（选填） */
    private MultipartFile cover;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getTraceKey() {
        return traceKey;
    }

    public void setTraceKey(String traceKey) {
        this.traceKey = traceKey;
    }

    public MultipartFile getCover() {
        return cover;
    }

    public void setCover(MultipartFile cover) {
        this.cover = cover;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }
}
