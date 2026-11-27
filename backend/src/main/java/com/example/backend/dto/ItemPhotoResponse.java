package com.example.backend.dto;

public class ItemPhotoResponse {
    private Integer idItemPhoto;
    private Integer itemId;
    private String title;
    private String img;
    private String imgUrl;

    public Integer getIdItemPhoto() { return idItemPhoto; }
    public void setIdItemPhoto(Integer idItemPhoto) { this.idItemPhoto = idItemPhoto; }
    public Integer getItemId() { return itemId; }
    public void setItemId(Integer itemId) { this.itemId = itemId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getImg() { return img; }
    public void setImg(String img) { this.img = img; }
    public String getImgUrl() { return imgUrl; }
    public void setImgUrl(String imgUrl) { this.imgUrl = imgUrl; }
}