package com.example.backend.dto;

import java.time.LocalDateTime;

public class ProjectComplaintResponse {
    private Integer idProjectComplaint;
    private Integer projectId;
    private String projectTitle;
    private String comment;
    private LocalDateTime timestamp;
    private Integer clientUserId;
    private String clientUsername;
    private String clientName;

    public Integer getIdProjectComplaint() { return idProjectComplaint; }
    public void setIdProjectComplaint(Integer idProjectComplaint) { this.idProjectComplaint = idProjectComplaint; }
    public Integer getProjectId() { return projectId; }
    public void setProjectId(Integer projectId) { this.projectId = projectId; }
    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    public Integer getClientUserId() { return clientUserId; }
    public void setClientUserId(Integer clientUserId) { this.clientUserId = clientUserId; }
    public String getClientUsername() { return clientUsername; }
    public void setClientUsername(String clientUsername) { this.clientUsername = clientUsername; }
    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }
}