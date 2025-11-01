package com.comp5348.store.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "transaction_logs")
public class TransactionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String serviceName;
    private String transactionType;
    private String orderNumber;
    private String statusCode;
    private String message;
    private LocalDateTime timestamp;

    public TransactionLog() {}

    public TransactionLog(String serviceName, String transactionType, String orderNumber,
                          String statusCode, String message) {
        this.serviceName = serviceName;
        this.transactionType = transactionType;
        this.orderNumber = orderNumber;
        this.statusCode = statusCode;
        this.message = message;
        this.timestamp = LocalDateTime.now();
    }

    // Getters and setters
}