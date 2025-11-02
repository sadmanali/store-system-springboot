package com.comp5348.store.service;

import com.comp5348.store.dto.EmailRequest;
import com.comp5348.store.dto.EmailResponse;
import com.comp5348.store.dto.EmailType;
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
            String body = "Your order has been confirmed!";
            
            return sendEmail(user.getEmail(), subject, body, EmailType.ORDER_CONFIRMED, order.getId());
        } catch (Exception e) {
            log.error("Failed to send order confirmation email for order {}: {}", order.getId(), e.getMessage());
            return false;
        }
    }
    
    public boolean sendOrderStatusUpdateEmail(Order order, User user, String newStatus) {
        try {
            String subject = "Order Status Update - Order #" + order.getOrderNumber();
            String body = "Your order status: " + newStatus;
            
            return sendEmail(user.getEmail(), subject, body, EmailType.ORDER_CONFIRMED, order.getId());
        } catch (Exception e) {
            log.error("Failed to send order status update email for order {}: {}", order.getId(), e.getMessage());
            return false;
        }
    }
    
    public boolean sendDeliveryStatusEmail(Order order, User user, String deliveryStatus) {
        try {
            String subject = "Delivery Status Update - Order #" + order.getOrderNumber();
            String body = "Delivery status: " + deliveryStatus;
            
            EmailType emailType;
            switch (deliveryStatus.toUpperCase()) {
                case "PICKED_UP":
                    emailType = EmailType.PICKED_UP;
                    break;
                case "IN_TRANSIT":
                    emailType = EmailType.IN_TRANSIT;
                    break;
                case "DELIVERED":
                    emailType = EmailType.DELIVERED;
                    break;
                case "LOST":
                    emailType = EmailType.PACKAGE_LOST;
                    break;
                default:
                    emailType = EmailType.ORDER_CONFIRMED;
            }
            
            return sendEmail(user.getEmail(), subject, body, emailType, order.getId());
        } catch (Exception e) {
            log.error("Failed to send delivery status email for order {}: {}", order.getId(), e.getMessage());
            return false;
        }
    }
    
    public boolean sendLostPackageEmail(Order order, User user) {
        try {
            String subject = "Package Lost Notification and Refund - Order #" + order.getOrderNumber();
            String body = "Your package was lost. Refund processed.";
            
            return sendEmail(user.getEmail(), subject, body, EmailType.REFUND_ISSUED, order.getId());
        } catch (Exception e) {
            log.error("Failed to send lost package email for order {}: {}", order.getId(), e.getMessage());
            return false;
        }
    }
    
    private boolean sendEmail(String to, String subject, String body, EmailType type, Long orderId) {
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