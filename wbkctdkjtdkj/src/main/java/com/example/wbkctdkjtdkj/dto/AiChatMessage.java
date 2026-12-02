package com.example.wbkctdkjtdkj.dto;

/**
 * AI 对话中的单条消息（仅用于小程序把上下文带给后端）
 */
public class AiChatMessage {

    private String role;
    private String content;

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
