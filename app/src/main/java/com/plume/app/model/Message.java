package com.plume.app.model;

public class Message {
    private long id;
    private long chatId;
    private String role;
    private String content;
    private long createdAt;

    public Message() {
    }

    public Message(long chatId, String role, String content, long createdAt) {
        this.chatId = chatId;
        this.role = role;
        this.content = content;
        this.createdAt = createdAt;
    }

    public Message(long id, long chatId, String role, String content, long createdAt) {
        this.id = id;
        this.chatId = chatId;
        this.role = role;
        this.content = content;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getChatId() {
        return chatId;
    }

    public void setChatId(long chatId) {
        this.chatId = chatId;
    }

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

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}