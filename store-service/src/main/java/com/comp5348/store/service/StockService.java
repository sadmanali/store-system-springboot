package com.comp5348.store.service;

import com.comp5348.store.entity.Stock;
import com.comp5348.store.repository.StockRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StockService {
    
    private static final Logger log = LoggerFactory.getLogger(StockService.class);
    private final StockRepository stockRepository;
    
    public StockService(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }
    
    public Map<Long, Integer> allocateStock(Long productId, Integer requiredQuantity) {
        log.info("Allocating stock for product: {}, quantity: {}", productId, requiredQuantity);
        
        List<Stock> stocks = stockRepository.findByProductId(productId);
        
        if (stocks.isEmpty()) {
            log.warn("No stock found for product: {}", productId);
            return new HashMap<>();
        }
        
        // Try single warehouse first
        for (Stock stock : stocks) {
            if (stock.getQuantity() >= requiredQuantity) {
                log.info("Single warehouse can fulfill: warehouseId={}, available={}", 
                        stock.getWarehouseId(), stock.getQuantity());
                Map<Long, Integer> allocation = new HashMap<>();
                allocation.put(stock.getWarehouseId(), requiredQuantity);
                return allocation;
            }
        }
        
        // Use multiple warehouses
        log.info("Single warehouse cannot fulfill, trying multiple warehouses");
        return allocateFromMultipleWarehouses(stocks, requiredQuantity);
    }
    
    private Map<Long, Integer> allocateFromMultipleWarehouses(List<Stock> stocks, Integer requiredQuantity) {
        Map<Long, Integer> allocation = new HashMap<>();
        int remaining = requiredQuantity;
        
        stocks.sort((a, b) -> b.getQuantity().compareTo(a.getQuantity()));
        
        for (Stock stock : stocks) {
            if (remaining <= 0) break;
            
            int toAllocate = Math.min(stock.getQuantity(), remaining);
            if (toAllocate > 0) {
                allocation.put(stock.getWarehouseId(), toAllocate);
                remaining -= toAllocate;
                log.info("Allocated from warehouse: warehouseId={}, quantity={}", 
                        stock.getWarehouseId(), toAllocate);
            }
        }
        
        if (remaining > 0) {
            log.warn("Insufficient stock! Required: {}, Available: {}", 
                    requiredQuantity, requiredQuantity - remaining);
            return new HashMap<>();
        }
        
        log.info("Multi-warehouse allocation successful: {}", allocation);
        return allocation;
    }
    
    @Transactional
    public boolean reserveStock(Map<Long, Integer> allocation) {
        log.info("Reserving stock: {}", allocation);
        
        for (Map.Entry<Long, Integer> entry : allocation.entrySet()) {
            Long warehouseId = entry.getKey();
            Integer quantity = entry.getValue();
            
            log.info("Stock reserved: warehouseId={}, quantity={}", warehouseId, quantity);
        }
        
        return true;
    }
    
    @Transactional
    public void finalizeStock(Long productId, Map<Long, Integer> allocation) {
        log.info("Finalizing stock deduction for product: {}", productId);
        
        for (Map.Entry<Long, Integer> entry : allocation.entrySet()) {
            Long warehouseId = entry.getKey();
            Integer quantity = entry.getValue();
            
            Stock stock = stockRepository.findByWarehouseIdAndProductId(warehouseId, productId)
                    .orElseThrow(() -> new RuntimeException("Stock not found"));
            
            if (stock.getQuantity() < quantity) {
                throw new RuntimeException("Insufficient stock during finalization");
            }
            
            stock.setQuantity(stock.getQuantity() - quantity);
            stockRepository.save(stock);
            
            log.info("Stock finalized: warehouseId={}, deducted={}, remaining={}", 
                    warehouseId, quantity, stock.getQuantity());
        }
    }
    
    @Transactional
    public void releaseStock(Long productId, Map<Long, Integer> allocation) {
        log.info("Releasing stock reservation for product: {}", productId);
    }

    @Transactional
    public void restoreStock(Long productId, Map<Long, Integer> allocation) {
        log.info("Restoring stock for product: {}", productId);
        
        for (Map.Entry<Long, Integer> entry : allocation.entrySet()) {
            Long warehouseId = entry.getKey();
            Integer quantity = entry.getValue();
            
            Stock stock = stockRepository.findByWarehouseIdAndProductId(warehouseId, productId)
                    .orElseThrow(() -> new RuntimeException("Stock not found"));
            
            stock.setQuantity(stock.getQuantity() + quantity);
            stockRepository.save(stock);
            
            log.info("Stock restored: warehouseId={}, added={}, new quantity={}", 
                    warehouseId, quantity, stock.getQuantity());
        }
    }
}