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
 * 果树成长记录
 * 用户每一次照料动作（浇水、施肥、除草、修剪、拍照、采摘）都会新增一条记录
 */
@Entity
@Table(name = "tree_log", indexes = {
        @Index(name = "idx_log_tree", columnList = "treeKey")
})
public class TreeLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属果树编号 */
    @Column(nullable = false, length = 40)
    private String treeKey;

    /** 动作标识：WATER / FERTILIZE / WEED / PRUNE / PHOTO / HARVEST */
    @Column(nullable = false, length = 20)
    private String action;

    /** 本次行动的文字说明 */
    @Lob
    @Column(columnDefinition = "TEXT")
    private String content;

    /** 图片文件名，多张以英文逗号分隔 */
    @Lob
    @Column(columnDefinition = "TEXT")
    private String images;

    /** 现场视频文件名，委托照料完成后写入 */
    @Column(length = 120)
    private String video;

    /** 记录时间 */
    @Column(nullable = false)
    private LocalDateTime createdAt;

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

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getImages() {
        return images;
    }

    public void setImages(String images) {
        this.images = images;
    }

    public String getVideo() {
        return video;
    }

    public void setVideo(String video) {
        this.video = video;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
