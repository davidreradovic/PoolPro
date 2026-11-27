package com.example.backend.dto;

import com.example.backend.entity.Task;
import java.time.LocalDate;

public class ProjectTaskResponse {
    private Integer idTask;
    private String title;
    private String description;
    private Task.TaskStatus status;
    private LocalDate deadline;
    private String employee;

    public Integer getIdTask() { return idTask; }
    public void setIdTask(Integer idTask) { this.idTask = idTask; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Task.TaskStatus getStatus() { return status; }
    public void setStatus(Task.TaskStatus status) { this.status = status; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public String getEmployee() { return employee; }
    public void setEmployee(String employee) { this.employee = employee; }
}