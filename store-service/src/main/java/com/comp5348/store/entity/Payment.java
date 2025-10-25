package com.comp5348.store.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payment")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Payment {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "order_id", unique = true, nullable = false)
    private Long orderId;
    
    @Column(name = "status_code", nullable = false, length = 20)
    private String statusCode;
    
    @Column(name = "payment_id", unique = true, nullable = false, length = 100)
    private String paymentId;
    
    @Column(name = "idempotency_key", unique = true, length = 100)
    private String idempotencyKey;
    
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;
    
    @Column(name = "payment_date", nullable = false)
    private LocalDateTime paymentDate = LocalDateTime.now();
    
    @Column(name = "transaction_reference")
    private String transactionReference;
}