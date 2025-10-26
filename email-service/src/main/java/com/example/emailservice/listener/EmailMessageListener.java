package com.example.emailservice.listener;

import com.example.emailservice.dto.EmailRequest;
import com.example.emailservice.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class EmailMessageListener {
    
    private static final Logger logger = LoggerFactory.getLogger(EmailMessageListener.class);
    
    @Autowired
    private EmailService emailService;

    @RabbitListener(queues = "email.queue")
    public void handleEmailMessage(EmailRequest emailRequest) {
        try {
            logger.info("Received email message from queue: {}", emailRequest);
            emailService.sendEmail(emailRequest);
            logger.info("Email message processed successfully for order: {}", emailRequest.getOrderId());
        } catch (Exception e) {
            logger.error("Failed to process email message: {}", e.getMessage(), e);
            throw e;
        }
    }

    @RabbitListener(queues = "email.dlq")
    public void handleDeadLetterMessage(EmailRequest emailRequest) {
        logger.error("Email message failed after all retries. Moving to dead letter queue. Order: {}", 
                    emailRequest.getOrderId());
    }
}
