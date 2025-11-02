package com.comp5348.store.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "delivery_event")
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
    
    @JsonIgnore
    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt = LocalDateTime.now();
    
    @Column(columnDefinition = "TEXT")
    private String meta;
    
    // Constructors
    public DeliveryEvent() {}
    
    public DeliveryEvent(Long id, Long orderId, String eventId, String status, LocalDateTime occurredAt, String meta) {
        this.id = id;
        this.orderId = orderId;
        this.eventId = eventId;
        this.status = status;
        this.occurredAt = occurredAt;
        this.meta = meta;
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public LocalDateTime getOccurredAt() { return occurredAt; }
    public void setOccurredAt(LocalDateTime occurredAt) { this.occurredAt = occurredAt; }
    
    public String getMeta() { return meta; }
    public void setMeta(String meta) { this.meta = meta; }
}