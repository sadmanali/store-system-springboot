package com.comp5348.store.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class EmailResponse {
    private String messageId;
    private String status;
    @JsonIgnore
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
    @JsonIgnore
    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
