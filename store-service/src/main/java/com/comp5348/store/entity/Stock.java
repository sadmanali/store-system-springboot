package com.comp5348.store.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock")
@IdClass(Stock.StockId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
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
    
    @Column(name = "last_updated", nullable = false)
    private LocalDateTime lastUpdated = LocalDateTime.now();
    
    // Composite Primary Key Class
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StockId implements Serializable {
        private Long warehouseId;
        private Long productId;
    }
}