package com.comp5348.store.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "delivery_event")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryEvent {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "order_id", nullable = false)
    private Long orderId;
    
    @Column(name = "event_id", unique = true, nullable = false, length = 100)
    private String eventId;
    
    @Column(nullable = false, length = 20)
    private String status;
    
    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt = LocalDateTime.now();
    
    @Column(columnDefinition = "TEXT")
    private String meta;
}