package com.comp5348.store.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "stock")
@IdClass(Stock.StockId.class)
public class Stock {
    
    @Id
    @Column(name = "warehouse_id")
    private Long warehouseId;
    
    @Id
    @Column(name = "product_id")
    private Long productId;
    
    @Column(nullable = false)
    private Integer quantity = 0;
    
    @Version
    @Column(nullable = false)
    private Integer version = 0;
    
    @JsonIgnore
    @Column(name = "last_updated", nullable = false)
    private LocalDateTime lastUpdated = LocalDateTime.now();
    
    // Constructors
    public Stock() {}
    
    public Stock(Long warehouseId, Long productId, Integer quantity, Integer version, LocalDateTime lastUpdated) {
        this.warehouseId = warehouseId;
        this.productId = productId;
        this.quantity = quantity;
        this.version = version;
        this.lastUpdated = lastUpdated;
    }
    
    // Getters and Setters
    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
    
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    
    public LocalDateTime getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(LocalDateTime lastUpdated) { this.lastUpdated = lastUpdated; }
    
    // Composite Primary Key Class
    public static class StockId implements Serializable {
        private Long warehouseId;
        private Long productId;
        
        public StockId() {}
        
        public StockId(Long warehouseId, Long productId) {
            this.warehouseId = warehouseId;
            this.productId = productId;
        }
        
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        
        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            StockId stockId = (StockId) o;
            return Objects.equals(warehouseId, stockId.warehouseId) && 
                   Objects.equals(productId, stockId.productId);
        }
        
        @Override
        public int hashCode() {
            return Objects.hash(warehouseId, productId);
        }
    }
}