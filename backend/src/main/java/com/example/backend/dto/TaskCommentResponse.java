package com.example.backend.dto;

import java.time.LocalDateTime;

public class TaskCommentResponse {
    private Integer idTaskComment;
    private Integer taskId;
    private Integer userId;
    private String username;
    private String content;
    private LocalDateTime timestamp;
    private Integer replyId;

    public Integer getIdTaskComment() { return idTaskComment; }
    public void setIdTaskComment(Integer idTaskComment) { this.idTaskComment = idTaskComment; }
    public Integer getTaskId() { return taskId; }
    public void setTaskId(Integer taskId) { this.taskId = taskId; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    public Integer getReplyId() { return replyId; }
    public void setReplyId(Integer replyId) { this.replyId = replyId; }
}