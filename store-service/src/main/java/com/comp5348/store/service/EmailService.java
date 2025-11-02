package com.comp5348.store.service;

import com.comp5348.store.dto.EmailRequest;
import com.comp5348.store.dto.EmailResponse;
import com.comp5348.store.entity.Order;
import com.comp5348.store.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class EmailService {
    
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    
    private final RestTemplate restTemplate;
    private final String emailServiceUrl;
    
    public EmailService(RestTemplate restTemplate, @Value("${email.service.url}") String emailServiceUrl) {
        this.restTemplate = restTemplate;
        this.emailServiceUrl = emailServiceUrl;
    }
    
    public boolean sendOrderConfirmationEmail(Order order, User user) {
        try {
            String subject = "Order Confirmation - Order #" + order.getOrderNumber();
            String body = String.format(
                "Dear %s,\n\n" +
                "Your order has been successfully created!\n\n" +
                "Order Details:\n" +
                "Order Number: %s\n" +
                "Order Amount: $%.2f\n" +
                "Order Status: %s\n" +
                "Order Date: %s\n\n" +
                "Thank you for your purchase!",
                user.getFullName() != null ? user.getFullName() : user.getUsername(),
                order.getOrderNumber(),
                order.getTotalAmount(),
                order.getStatusCode(),
                order.getOrderDate()
            );
            
            return sendEmail(user.getEmail(), subject, body, "ORDER_CONFIRMATION", order.getId());
        } catch (Exception e) {
            log.error("Failed to send order confirmation email for order {}: {}", order.getId(), e.getMessage());
            return false;
        }
    }
    
    public boolean sendOrderStatusUpdateEmail(Order order, User user, String newStatus) {
        try {
            String subject = "Order Status Update - Order #" + order.getOrderNumber();
            String body = String.format(
                "Dear %s,\n\n" +
                "Your order status has been updated!\n\n" +
                "Order Details:\n" +
                "Order Number: %s\n" +
                "New Status: %s\n" +
                "Update Time: %s\n\n" +
                "Thank you for your patience!",
                user.getFullName() != null ? user.getFullName() : user.getUsername(),
                order.getOrderNumber(),
                newStatus,
                order.getUpdatedAt()
            );
            
            return sendEmail(user.getEmail(), subject, body, "ORDER_STATUS_UPDATE", order.getId());
        } catch (Exception e) {
            log.error("Failed to send order status update email for order {}: {}", order.getId(), e.getMessage());
            return false;
        }
    }
    
    public boolean sendDeliveryStatusEmail(Order order, User user, String deliveryStatus) {
        try {
            String subject = "Delivery Status Update - Order #" + order.getOrderNumber();
            String body = String.format(
                "Dear %s,\n\n" +
                "Your order delivery status has been updated!\n\n" +
                "Order Details:\n" +
                "Order Number: %s\n" +
                "Delivery Status: %s\n" +
                "Update Time: %s\n\n" +
                "Thank you for choosing our service!",
                user.getFullName() != null ? user.getFullName() : user.getUsername(),
                order.getOrderNumber(),
                deliveryStatus,
                order.getUpdatedAt()
            );
            
            return sendEmail(user.getEmail(), subject, body, "DELIVERY_STATUS_UPDATE", order.getId());
        } catch (Exception e) {
            log.error("Failed to send delivery status email for order {}: {}", order.getId(), e.getMessage());
            return false;
        }
    }
    
    public boolean sendLostPackageEmail(Order order, User user) {
        try {
            String subject = "Package Lost Notification and Refund - Order #" + order.getOrderNumber();
            String body = String.format(
                "Dear %s,\n\n" +
                "We regret to inform you that your package was lost during delivery.\n\n" +
                "Order Details:\n" +
                "Order Number: %s\n" +
                "Order Amount: $%.2f\n\n" +
                "We have processed a full refund for you. The refund will be credited to your account within 3-5 business days.\n\n" +
                "We sincerely apologize for any inconvenience caused.",
                user.getFullName() != null ? user.getFullName() : user.getUsername(),
                order.getOrderNumber(),
                order.getTotalAmount()
            );
            
            return sendEmail(user.getEmail(), subject, body, "LOST_PACKAGE_REFUND", order.getId());
        } catch (Exception e) {
            log.error("Failed to send lost package email for order {}: {}", order.getId(), e.getMessage());
            return false;
        }
    }
    
    private boolean sendEmail(String to, String subject, String body, String type, Long orderId) {
        try {
            String url = emailServiceUrl + "/email/send";
            
            EmailRequest request = new EmailRequest(to, subject, body, type, orderId);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<EmailRequest> entity = new HttpEntity<>(request, headers);
            
            log.info("Sending email to {} for order {}: {}", to, orderId, subject);
            
            ResponseEntity<EmailResponse> response = restTemplate.postForEntity(url, entity, EmailResponse.class);
            
            if (response.getStatusCode().is2xxSuccessful()) {
                EmailResponse emailResponse = response.getBody();
                log.info("Email sent successfully: messageId={}, status={}", 
                        emailResponse != null ? emailResponse.getMessageId() : "unknown",
                        emailResponse != null ? emailResponse.getStatus() : "unknown");
                return true;
            } else {
                log.error("Email service returned error status: {}", response.getStatusCode());
                return false;
            }
        } catch (Exception e) {
            log.error("Error calling email service: {}", e.getMessage());
            return false;
        }
    }
}