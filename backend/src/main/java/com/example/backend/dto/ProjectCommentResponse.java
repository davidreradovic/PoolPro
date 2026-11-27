package com.example.backend.dto;

import java.time.LocalDateTime;

public class ProjectCommentResponse {
    private Integer idProjectComment;
    private Integer projectId;
    private Integer userId;
    private String username;
    private String content;
    private LocalDateTime timestamp;
    private Integer replyId;

    public Integer getIdProjectComment() { return idProjectComment; }
    public void setIdProjectComment(Integer idProjectComment) { this.idProjectComment = idProjectComment; }
    public Integer getProjectId() { return projectId; }
    public void setProjectId(Integer projectId) { this.projectId = projectId; }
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