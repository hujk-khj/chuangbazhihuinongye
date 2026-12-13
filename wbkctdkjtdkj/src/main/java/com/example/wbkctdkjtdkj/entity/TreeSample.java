package com.example.wbkctdkjtdkj.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 树苗缺肥识别训练样本
 * 管理员在后台拍照上传树苗照片，先把样本积累起来，
 * 等缺肥识别模型训练完成后，直接读取这些样本训练 / 校验模型
 */
@Entity
@Table(name = "tree_sample")
public class TreeSample {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 图片文件名，保存在 image 目录，通过 /image/文件名 访问 */
    @Column(nullable = false, length = 120)
    private String fileName;

    /** 缺肥标签：待标注 / 缺氮 / 缺磷 / 缺钾 / 缺铁 / 缺钙 */
    @Column(nullable = false, length = 20)
    private String label;

    /** 备注：树龄、品种、叶片症状等，便于后续标注训练 */
    @Column(length = 200)
    private String note;

    /** 上传者：小程序农户账号用户名，后台管理员上传时为空 */
    @Column(length = 50)
    private String uploader;

    /** 上传时间 */
    @Column(nullable = false)
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getUploader() {
        return uploader;
    }

    public void setUploader(String uploader) {
        this.uploader = uploader;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /** 页面展示用的上传时间 */
    public String getCreatedAtText() {
        return createdAt == null ? "" : createdAt.format(DATE_TIME_FORMATTER);
    }
}
