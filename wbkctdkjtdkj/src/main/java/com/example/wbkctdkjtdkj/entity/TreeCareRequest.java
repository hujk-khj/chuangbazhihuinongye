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
 * 照料委托
 * 用户对领养的果树发起浇水 / 施肥 / 采摘委托，农户端收到后处理，
 * 处理时必须上传现场视频，视频回传给用户查看
 */
@Entity
@Table(name = "tree_care_request", indexes = {
        @Index(name = "idx_care_tree", columnList = "treeKey"),
        @Index(name = "idx_care_status", columnList = "status")
})
public class TreeCareRequest {

    /** 待农户处理 */
    public static final String STATUS_PENDING = "PENDING";
    /** 农户已上传视频完成 */
    public static final String STATUS_DONE = "DONE";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属果树编号 */
    @Column(nullable = false, length = 40)
    private String treeKey;

    /** 委托用户 id */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** 委托用户昵称快照 */
    @Column(name = "user_name", nullable = false, length = 50)
    private String userName;

    /** 果树名称快照，便于农户端直接显示 */
    @Column(name = "tree_name", nullable = false, length = 30)
    private String treeName;

    /** 委托动作：WATER / FERTILIZE / HARVEST */
    @Column(nullable = false, length = 20)
    private String action;

    /** 用户备注，可为空 */
    @Lob
    @Column(columnDefinition = "TEXT")
    private String note;

    /** 状态：PENDING / DONE */
    @Column(nullable = false, length = 10)
    private String status;

    /** 农户上传的视频文件名，完成时写入 */
    @Column(name = "video_file", length = 120)
    private String videoFile;

    /** 农户处理说明，可为空 */
    @Lob
    @Column(columnDefinition = "TEXT")
    private String replyNote;

    /** 委托时间 */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /** 完成时间 */
    @Column(name = "done_at")
    private LocalDateTime doneAt;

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

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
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

    public String getVideoFile() {
        return videoFile;
    }

    public void setVideoFile(String videoFile) {
        this.videoFile = videoFile;
    }

    public String getReplyNote() {
        return replyNote;
    }

    public void setReplyNote(String replyNote) {
        this.replyNote = replyNote;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getDoneAt() {
        return doneAt;
    }

    public void setDoneAt(LocalDateTime doneAt) {
        this.doneAt = doneAt;
    }
}
