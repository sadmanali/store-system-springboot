package com.example.emailservice.dto;

import com.example.emailservice.model.EmailType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class EmailRequest {
    @NotBlank(message = "To email is required")
    @Email(message = "Invalid email format")
    private String to;
    
    @NotBlank(message = "Subject is required")
    private String subject;
    
    @NotBlank(message = "Body is required")
    private String body;
    
    @NotNull(message = "Email type is required")
    private EmailType type;
    
    @NotNull(message = "Order ID is required")
    private Long orderId;

    // Constructors
    public EmailRequest() {}

    public EmailRequest(String to, String subject, String body, EmailType type, Long orderId) {
        this.to = to;
        this.subject = subject;
        this.body = body;
        this.type = type;
        this.orderId = orderId;
    }

    // Getters and Setters
    public String getTo() {
        return to;
    }

    public void setTo(String to) {
        this.to = to;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public EmailType getType() {
        return type;
    }

    public void setType(EmailType type) {
        this.type = type;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }
}
