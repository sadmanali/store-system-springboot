package com.example.emailservice.dto;

import java.time.LocalDateTime;

public class EmailResponse {
    private String messageId;
    private String status;
    private LocalDateTime timestamp;

    // Constructors
    public EmailResponse() {}

    public EmailResponse(String messageId, String status, LocalDateTime timestamp) {
        this.messageId = messageId;
        this.status = status;
        this.timestamp = timestamp;
    }

    // Getters and Setters
    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
