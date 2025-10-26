package com.comp5348.store.repository;

import com.comp5348.store.entity.DeliveryEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface DeliveryEventRepository extends JpaRepository<DeliveryEvent, Long> {
    
    List<DeliveryEvent> findByOrderIdOrderByOccurredAtAsc(Long orderId);
    
    Optional<DeliveryEvent> findByEventId(String eventId);
    
    boolean existsByEventId(String eventId);
}