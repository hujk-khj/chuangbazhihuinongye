package com.example.wbkctdkjtdkj.dto;

import java.util.List;

/**
 * 果树照料记录提交表单
 */
public class TreeLogForm {

    /** 当前登录的小程序用户 id，用于校验果树归属 */
    private Long userId;

    /** 动作标识：WATER / FERTILIZE / WEED / PRUNE / PHOTO / HARVEST */
    private String action;

    /** 文字说明 */
    private String content;

    /** 已上传图片的文件名列表 */
    private List<String> images;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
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

    public List<String> getImages() {
        return images;
    }

    public void setImages(List<String> images) {
        this.images = images;
    }
}
