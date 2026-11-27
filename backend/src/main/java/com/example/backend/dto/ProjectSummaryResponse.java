package com.example.backend.dto;

import com.example.backend.entity.Project;

public class ProjectSummaryResponse {
    private Integer idProject;
    private String title;
    private Project.ProjectStatus status;

    public Integer getIdProject() { return idProject; }
    public void setIdProject(Integer idProject) { this.idProject = idProject; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Project.ProjectStatus getStatus() { return status; }
    public void setStatus(Project.ProjectStatus status) { this.status = status; }
}