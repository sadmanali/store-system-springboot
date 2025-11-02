package com.comp5348.store.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "delivery")
public class Delivery {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "order_id", unique = true, nullable = false)
    private Long orderId;
    
    @Column(name = "status_code", nullable = false, length = 20)
    private String statusCode;
    
    @Column(name = "delivery_id", unique = true, nullable = false, length = 100)
    private String deliveryId;
    
    @JsonIgnore
    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt = LocalDateTime.now();
    
    @JsonIgnore
    @Column(name = "picked_up_at")
    private LocalDateTime pickedUpAt;
    
    @JsonIgnore
    @Column(name = "in_transit_at")
    private LocalDateTime inTransitAt;
    
    @JsonIgnore
    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;
    
    @Column(name = "tracking_notes", columnDefinition = "TEXT")
    private String trackingNotes;
    
    // Constructors
    public Delivery() {}
    
    public Delivery(Long id, Long orderId, String statusCode, String deliveryId, LocalDateTime requestedAt, 
                    LocalDateTime pickedUpAt, LocalDateTime inTransitAt, LocalDateTime deliveredAt, String trackingNotes) {
        this.id = id;
        this.orderId = orderId;
        this.statusCode = statusCode;
        this.deliveryId = deliveryId;
        this.requestedAt = requestedAt;
        this.pickedUpAt = pickedUpAt;
        this.inTransitAt = inTransitAt;
        this.deliveredAt = deliveredAt;
        this.trackingNotes = trackingNotes;
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    
    public String getStatusCode() { return statusCode; }
    public void setStatusCode(String statusCode) { this.statusCode = statusCode; }
    
    public String getDeliveryId() { return deliveryId; }
    public void setDeliveryId(String deliveryId) { this.deliveryId = deliveryId; }
    
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public void setRequestedAt(LocalDateTime requestedAt) { this.requestedAt = requestedAt; }
    
    public LocalDateTime getPickedUpAt() { return pickedUpAt; }
    public void setPickedUpAt(LocalDateTime pickedUpAt) { this.pickedUpAt = pickedUpAt; }
    
    public LocalDateTime getInTransitAt() { return inTransitAt; }
    public void setInTransitAt(LocalDateTime inTransitAt) { this.inTransitAt = inTransitAt; }
    
    public LocalDateTime getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(LocalDateTime deliveredAt) { this.deliveredAt = deliveredAt; }
    
    public String getTrackingNotes() { return trackingNotes; }
    public void setTrackingNotes(String trackingNotes) { this.trackingNotes = trackingNotes; }
}