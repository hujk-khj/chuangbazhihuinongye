package com.example.wbkctdkjtdkj.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

/**
 * 溯源信息录入表单
 * 字段对应：产品名字、种植、施肥、采摘、包装、销售
 */
public class TraceForm {

    @NotBlank(message = "请输入产品名称")
    @Size(max = 100, message = "产品名称不能超过 100 个字符")
    private String productName;

    @Size(max = 500, message = "种植信息不能超过 500 个字符")
    private String planting;

    @Size(max = 500, message = "施肥信息不能超过 500 个字符")
    private String fertilizing;

    @Size(max = 500, message = "管护信息不能超过 500 个字符")
    private String care;

    @Size(max = 500, message = "采摘信息不能超过 500 个字符")
    private String harvesting;

    @Size(max = 500, message = "包装信息不能超过 500 个字符")
    private String packaging;

    @Size(max = 500, message = "质检报告不能超过 500 个字符")
    private String qualityReport;

    @Size(max = 500, message = "销售信息不能超过 500 个字符")
    private String sales;

    /** 各环节上传图片（非必填，可一次选择多张，数量不限） */
    private MultipartFile[] plantingImages;

    private MultipartFile[] fertilizingImages;

    private MultipartFile[] careImages;

    private MultipartFile[] harvestingImages;

    private MultipartFile[] packagingImages;

    private MultipartFile[] salesImages;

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

    public String getQualityReport() {
        return qualityReport;
    }

    public void setQualityReport(String qualityReport) {
        this.qualityReport = qualityReport;
    }

    public String getSales() {
        return sales;
    }

    public void setSales(String sales) {
        this.sales = sales;
    }

    public MultipartFile[] getPlantingImages() {
        return plantingImages;
    }

    public void setPlantingImages(MultipartFile[] plantingImages) {
        this.plantingImages = plantingImages;
    }

    public MultipartFile[] getFertilizingImages() {
        return fertilizingImages;
    }

    public void setFertilizingImages(MultipartFile[] fertilizingImages) {
        this.fertilizingImages = fertilizingImages;
    }

    public MultipartFile[] getCareImages() {
        return careImages;
    }

    public void setCareImages(MultipartFile[] careImages) {
        this.careImages = careImages;
    }

    public MultipartFile[] getHarvestingImages() {
        return harvestingImages;
    }

    public void setHarvestingImages(MultipartFile[] harvestingImages) {
        this.harvestingImages = harvestingImages;
    }

    public MultipartFile[] getPackagingImages() {
        return packagingImages;
    }

    public void setPackagingImages(MultipartFile[] packagingImages) {
        this.packagingImages = packagingImages;
    }

    public MultipartFile[] getSalesImages() {
        return salesImages;
    }

    public void setSalesImages(MultipartFile[] salesImages) {
        this.salesImages = salesImages;
    }
}
