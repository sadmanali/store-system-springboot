package com.example.emailservice.model;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class EmailLog {
    private String messageId;
    private String to;
    private String subject;
    private String body;
    private String type;
    private Long orderId;
    private String status;
    @JsonIgnore
    private LocalDateTime timestamp;

    public EmailLog() {}

    public EmailLog(String messageId, String to, String subject, String body, 
                    String type, Long orderId, String status, LocalDateTime timestamp) {
        this.messageId = messageId;
        this.to = to;
        this.subject = subject;
        this.body = body;
        this.type = type;
        this.orderId = orderId;
        this.status = status;
        this.timestamp = timestamp;
    }

    // Getters and Setters
    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }

    public String getTo() { return to; }
    public void setTo(String to) { this.to = to; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @JsonIgnore
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}