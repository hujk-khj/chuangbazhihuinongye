package com.example.wbkctdkjtdkj.dto;

import java.util.List;

/**
 * 小程序农户端 AI 对话请求
 */
public class AiChatForm {

    private String username;
    private String question;
    private List<AiChatMessage> history;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public List<AiChatMessage> getHistory() {
        return history;
    }

    public void setHistory(List<AiChatMessage> history) {
        this.history = history;
    }
}
