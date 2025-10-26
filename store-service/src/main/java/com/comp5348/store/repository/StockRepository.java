package com.comp5348.store.repository;

import com.comp5348.store.entity.Stock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface StockRepository extends JpaRepository<Stock, Stock.StockId> {
    
    Optional<Stock> findByWarehouseIdAndProductId(Long warehouseId, Long productId);
    
    List<Stock> findByProductId(Long productId);
    
    @Query("SELECT s FROM Stock s WHERE s.productId = ?1 AND s.quantity >= ?2")
    List<Stock> findAvailableStock(Long productId, Integer requiredQuantity);
}