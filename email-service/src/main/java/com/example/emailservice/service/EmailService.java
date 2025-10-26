package com.example.emailservice.service;

import com.example.emailservice.dto.EmailRequest;
import com.example.emailservice.dto.EmailResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class EmailService {
    
    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    public EmailResponse sendEmail(EmailRequest emailRequest) {
        // Generate unique message ID
        String messageId = UUID.randomUUID().toString();
        
        // Log email details to console (as per requirements)
        logger.info("=== EMAIL NOTIFICATION ===");
        logger.info("Message ID: {}", messageId);
        logger.info("To: {}", emailRequest.getTo());
        logger.info("Subject: {}", emailRequest.getSubject());
        logger.info("Type: {}", emailRequest.getType());
        logger.info("Order ID: {}", emailRequest.getOrderId());
        logger.info("Body: {}", emailRequest.getBody());
        logger.info("Timestamp: {}", LocalDateTime.now());
        logger.info("==========================");
        
        // Return success response
        return new EmailResponse(
            messageId,
            "SENT",
            LocalDateTime.now()
        );
    }
}
