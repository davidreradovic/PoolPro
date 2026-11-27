package com.example.backend.dto;

import java.math.BigDecimal;
import java.util.List;

public class CartResponse {
    private Integer idCart;
    private Integer clientId;
    private List<CartItemResponse> items;
    private BigDecimal total;

    public Integer getIdCart() { return idCart; }
    public void setIdCart(Integer idCart) { this.idCart = idCart; }
    public Integer getClientId() { return clientId; }
    public void setClientId(Integer clientId) { this.clientId = clientId; }
    public List<CartItemResponse> getItems() { return items; }
    public void setItems(List<CartItemResponse> items) { this.items = items; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
}