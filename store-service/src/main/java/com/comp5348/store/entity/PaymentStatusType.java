package com.comp5348.store.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "payment_status_type")
public class PaymentStatusType {
    
    @Id
    @Column(length = 20)
    private String code;
    
    @Column(unique = true, nullable = false, length = 100)
    private String name;
    
    // Constructors
    public PaymentStatusType() {}
    
    public PaymentStatusType(String code, String name) {
        this.code = code;
        this.name = name;
    }
    
    // Getters and Setters
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}