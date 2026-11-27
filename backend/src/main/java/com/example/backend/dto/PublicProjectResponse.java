package com.example.backend.dto;

import com.example.backend.entity.Project;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class PublicProjectResponse {
    private Integer idProject;
    private String title;
    private String description;
    private Project.ProjectStatus status;
    private LocalDateTime createdAt;
    private BigDecimal clientReview;
    private String reviewText;
    private List<TaskPhotoResponse> photos;

    public Integer getIdProject() { return idProject; }
    public void setIdProject(Integer idProject) { this.idProject = idProject; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Project.ProjectStatus getStatus() { return status; }
    public void setStatus(Project.ProjectStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public BigDecimal getClientReview() { return clientReview; }
    public void setClientReview(BigDecimal clientReview) { this.clientReview = clientReview; }
    public String getReviewText() { return reviewText; }
    public void setReviewText(String reviewText) { this.reviewText = reviewText; }
    public List<TaskPhotoResponse> getPhotos() { return photos; }
    public void setPhotos(List<TaskPhotoResponse> photos) { this.photos = photos; }
}