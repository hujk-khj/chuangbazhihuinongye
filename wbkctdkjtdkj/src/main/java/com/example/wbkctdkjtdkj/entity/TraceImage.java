package com.example.wbkctdkjtdkj.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * 溯源环节图片
 * 一个环节可以上传任意多张图片，每条记录以 traceKey 关联，
 * stage 取值：planting / fertilizing / harvesting / packaging / sales
 */
@Entity
@Table(name = "trace_image",
        indexes = @Index(name = "idx_trace_image_key", columnList = "trace_key"))
public class TraceImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属溯源码 */
    @Column(name = "trace_key", nullable = false, length = 64)
    private String traceKey;

    /** 环节标识 */
    @Column(nullable = false, length = 50)
    private String stage;

    /** image 目录下的文件名 */
    @Column(name = "file_name", nullable = false, length = 150)
    private String fileName;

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

    public String getStage() {
        return stage;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }
}
