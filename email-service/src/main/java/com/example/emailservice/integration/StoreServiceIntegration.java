package com.example.emailservice.integration;

import com.example.emailservice.dto.EmailRequest;
import com.example.emailservice.model.EmailType;
import com.example.emailservice.producer.EmailMessageProducer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Store Service Integration Example
 * This class demonstrates how Store Service can send email messages via RabbitMQ
 */
@Component
public class StoreServiceIntegration {
    
    @Autowired
    private EmailMessageProducer emailMessageProducer;
    
    /**
     * 1. Order confirmation email
     */
    public void sendOrderConfirmationEmail(Long orderId, String customerEmail, String customerName) {
        EmailRequest emailRequest = new EmailRequest(
            customerEmail,
            "Order Confirmation - Order #" + orderId,
            "Dear " + customerName + ",\n\n" +
            "Thank you for your order! Your order #" + orderId + " has been confirmed.\n\n" +
            "We will send you another email when your order ships.\n\n" +
            "Best regards,\nStore Team",
            EmailType.ORDER_CONFIRMED,
            orderId
        );
        
        emailMessageProducer.sendEmailMessage(emailRequest);
    }
    
    /**
     * 2. Payment failed notification
     */
    public void sendPaymentFailedEmail(Long orderId, String customerEmail, String customerName) {
        EmailRequest emailRequest = new EmailRequest(
            customerEmail,
            "Payment Failed - Order #" + orderId,
            "Dear " + customerName + ",\n\n" +
            "Unfortunately, we were unable to process your payment for order #" + orderId + ".\n\n" +
            "Please check your payment details and try again, or contact your bank.\n\n" +
            "Best regards,\nStore Team",
            EmailType.PAYMENT_FAILED,
            orderId
        );
        
        emailMessageProducer.sendEmailMessage(emailRequest);
    }
    
    /**
     * 3. Package pickup notification
     */
    public void sendPickedUpEmail(Long orderId, String customerEmail, String customerName) {
        EmailRequest emailRequest = new EmailRequest(
            customerEmail,
            "Package Picked Up - Order #" + orderId,
            "Dear " + customerName + ",\n\n" +
            "Great news! Your order #" + orderId + " has been picked up from our warehouse.\n\n" +
            "Your package is now on its way to you!\n\n" +
            "Best regards,\nStore Team",
            EmailType.PICKED_UP,
            orderId
        );
        
        emailMessageProducer.sendEmailMessage(emailRequest);
    }
    
    /**
     * 4. In transit notification
     */
    public void sendInTransitEmail(Long orderId, String customerEmail, String customerName) {
        EmailRequest emailRequest = new EmailRequest(
            customerEmail,
            "Package In Transit - Order #" + orderId,
            "Dear " + customerName + ",\n\n" +
            "Your order #" + orderId + " is now in transit and on its way to you!\n\n" +
            "You can track your package using the tracking number provided.\n\n" +
            "Best regards,\nStore Team",
            EmailType.IN_TRANSIT,
            orderId
        );
        
        emailMessageProducer.sendEmailMessage(emailRequest);
    }
    
    /**
     * 5. Delivery completed notification
     */
    public void sendDeliveredEmail(Long orderId, String customerEmail, String customerName) {
        EmailRequest emailRequest = new EmailRequest(
            customerEmail,
            "Package Delivered - Order #" + orderId,
            "Dear " + customerName + ",\n\n" +
            "Great news! Your order #" + orderId + " has been successfully delivered.\n\n" +
            "Thank you for shopping with us!\n\n" +
            "Best regards,\nStore Team",
            EmailType.DELIVERED,
            orderId
        );
        
        emailMessageProducer.sendEmailMessage(emailRequest);
    }
    
    /**
     * 6. Order cancellation confirmation
     */
    public void sendOrderCancelledEmail(Long orderId, String customerEmail, String customerName) {
        EmailRequest emailRequest = new EmailRequest(
            customerEmail,
            "Order Cancelled - Order #" + orderId,
            "Dear " + customerName + ",\n\n" +
            "Your order #" + orderId + " has been successfully cancelled.\n\n" +
            "A refund will be processed within 2-3 business days.\n\n" +
            "Best regards,\nStore Team",
            EmailType.ORDER_CANCELLED,
            orderId
        );
        
        emailMessageProducer.sendEmailMessage(emailRequest);
    }
    
    /**
     * 7. Refund processed notification
     */
    public void sendRefundProcessedEmail(Long orderId, String customerEmail, String customerName, Double refundAmount) {
        EmailRequest emailRequest = new EmailRequest(
            customerEmail,
            "Refund Processed - Order #" + orderId,
            "Dear " + customerName + ",\n\n" +
            "Your refund of $" + refundAmount + " for order #" + orderId + " has been processed.\n\n" +
            "The refund will appear in your account within 2-3 business days.\n\n" +
            "Best regards,\nStore Team",
            EmailType.PACKAGE_LOST_REFUND,
            orderId
        );
        
        emailMessageProducer.sendEmailMessage(emailRequest);
    }
}
