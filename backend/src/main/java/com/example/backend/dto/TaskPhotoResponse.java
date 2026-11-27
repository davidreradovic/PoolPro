package com.example.backend.dto;

public class TaskPhotoResponse {
    private Integer idPhoto;
    private Integer taskId;
    private String taskTitle;
    private String img;
    private String imgUrl;

    public Integer getIdPhoto() { return idPhoto; }
    public void setIdPhoto(Integer idPhoto) { this.idPhoto = idPhoto; }
    public Integer getTaskId() { return taskId; }
    public void setTaskId(Integer taskId) { this.taskId = taskId; }
    public String getTaskTitle() { return taskTitle; }
    public void setTaskTitle(String taskTitle) { this.taskTitle = taskTitle; }
    public String getImg() { return img; }
    public void setImg(String img) { this.img = img; }
    public String getImgUrl() { return imgUrl; }
    public void setImgUrl(String imgUrl) { this.imgUrl = imgUrl; }
}