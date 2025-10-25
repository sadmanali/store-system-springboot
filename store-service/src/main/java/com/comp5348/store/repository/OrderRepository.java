package com.comp5348.store.repository;

import com.comp5348.store.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    
    Optional<Order> findByOrderNumber(String orderNumber);
    
    Optional<Order> findByIdempotencyKey(String idempotencyKey);
    
    List<Order> findByUserId(Long userId);
    
    List<Order> findByStatusCode(String statusCode);
}