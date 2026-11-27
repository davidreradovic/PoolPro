package com.example.backend.dto;

import java.math.BigDecimal;

public class ItemReviewResponse {
    private Integer clientId;
    private String clientUsername;
    private Integer itemId;
    private String itemTitle;
    private BigDecimal review;
    private String description;

    public Integer getClientId() { return clientId; }
    public void setClientId(Integer clientId) { this.clientId = clientId; }
    public String getClientUsername() { return clientUsername; }
    public void setClientUsername(String clientUsername) { this.clientUsername = clientUsername; }
    public Integer getItemId() { return itemId; }
    public void setItemId(Integer itemId) { this.itemId = itemId; }
    public String getItemTitle() { return itemTitle; }
    public void setItemTitle(String itemTitle) { this.itemTitle = itemTitle; }
    public BigDecimal getReview() { return review; }
    public void setReview(BigDecimal review) { this.review = review; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}