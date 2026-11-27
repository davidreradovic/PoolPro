package com.example.backend.dto;

import java.util.List;

public class NotificationResponse {
    private List<LowStockItemResponse> lowStockItems;

    public List<LowStockItemResponse> getLowStockItems() { return lowStockItems; }
    public void setLowStockItems(List<LowStockItemResponse> lowStockItems) { this.lowStockItems = lowStockItems; }
}