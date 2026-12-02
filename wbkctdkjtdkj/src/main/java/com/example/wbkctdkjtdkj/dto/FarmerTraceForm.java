package com.example.wbkctdkjtdkj.dto;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 小程序农户端录入溯源码的请求体
 * images 结构：{ planting: [文件名, ...], fertilizing: [...], ... }
 */
public class FarmerTraceForm {

    private String productName;
    private String planting;
    private String fertilizing;
    private String care;
    private String harvesting;
    private String packaging;
    private String qualityReport;
    private String sales;
    private Map<String, List<String>> images = new LinkedHashMap<>();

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

    public Map<String, List<String>> getImages() {
        return images;
    }

    public void setImages(Map<String, List<String>> images) {
        this.images = images == null ? new LinkedHashMap<>() : images;
    }
}
