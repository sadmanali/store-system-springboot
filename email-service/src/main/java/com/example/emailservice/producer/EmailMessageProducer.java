package com.example.emailservice.producer;

import com.example.emailservice.dto.EmailRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class EmailMessageProducer {
    
    private static final Logger logger = LoggerFactory.getLogger(EmailMessageProducer.class);
    
    @Autowired
    private RabbitTemplate rabbitTemplate;
    
    private static final String EMAIL_EXCHANGE = "email.exchange";
    private static final String EMAIL_ROUTING_KEY = "email.routing.key";

    public void sendEmailMessage(EmailRequest emailRequest) {
        try {
            logger.info("Sending email message to queue: {}", emailRequest);
            
            rabbitTemplate.convertAndSend(EMAIL_EXCHANGE, EMAIL_ROUTING_KEY, emailRequest);
            
            logger.info("Email message sent successfully to queue for order: {}", emailRequest.getOrderId());
            
        } catch (Exception e) {
            logger.error("Failed to send email message to queue: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to send email message", e);
        }
    }
}
