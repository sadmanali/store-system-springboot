package com.comp5348.store.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonIgnore;
public class OrderResponse {
    
    private Long orderId;
    private String orderNumber;
    private Long userId;
    private String status;
    private BigDecimal totalAmount;
    @JsonIgnore
    private LocalDateTime orderDate;
    private String message;
    
    // Constructors
    public OrderResponse() {}
    
    public OrderResponse(Long orderId, String orderNumber, Long userId, String status, 
                        BigDecimal totalAmount, LocalDateTime orderDate, String message) {
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.userId = userId;
        this.status = status;
        this.totalAmount = totalAmount;
        this.orderDate = orderDate;
        this.message = message;
    }
    
    // Getters and Setters
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    
    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
    
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    
    @JsonIgnore
    public LocalDateTime getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDateTime orderDate) { this.orderDate = orderDate; }
    
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}