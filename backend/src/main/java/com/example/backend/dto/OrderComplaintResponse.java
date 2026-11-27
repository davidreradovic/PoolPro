package com.example.backend.dto;

import java.time.LocalDateTime;

public class OrderComplaintResponse {
    private Integer idOrderComplaint;
    private Integer orderId;
    private String comment;
    private LocalDateTime timestamp;
    private Integer clientUserId;
    private String clientUsername;
    private String clientName;

    public Integer getIdOrderComplaint() { return idOrderComplaint; }
    public void setIdOrderComplaint(Integer idOrderComplaint) { this.idOrderComplaint = idOrderComplaint; }
    public Integer getOrderId() { return orderId; }
    public void setOrderId(Integer orderId) { this.orderId = orderId; }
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