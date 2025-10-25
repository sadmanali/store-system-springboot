package com.comp5348.store.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "delivery_status_type")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryStatusType {
    
    @Id
    @Column(length = 20)
    private String code;
    
    @Column(unique = true, nullable = false, length = 100)
    private String name;
}